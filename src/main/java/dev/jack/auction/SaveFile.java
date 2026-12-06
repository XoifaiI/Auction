package dev.jack.auction;

import dev.jack.structures.DynamicArray;
import dev.jack.structures.IntHashTable;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/// Saves the whole auction to one binary file and loads it back.
///
/// Format version 2, written with DataOutputStream (big endian, strings via writeUTF):
///
/// ```
/// magic "AUCT", version
/// bidder count, then each bidder: id, name, address, phone, email
/// lot count, then each lot: id, title, description, type, year, guide pence, has image,
///   (image if it has one), bid count, the bids in accepted order (id, bidder id, pence, time),
///   then the status: 0 open, 1 sold + time, 2 withdrawn
/// times are epoch seconds then nanoseconds
/// ```
///
/// A save goes to a .tmp file first, which is then renamed over the old one in one step, so a
/// crash halfway through can't wreck the last good save.
///
/// Yes, this is probably overkill for this. But writing TLA+ specs teaches
/// you that the states you're sure can't happen are exactly the ones the model checker finds
/// first. A crash mid write, a truncated file, or a bid lower than the one before it would all
/// leave the auction in a state the rest of the code assumes is impossible. So loading checks
/// every invariant again, because I've been burned by "that can't happen" one too many times.
public final class SaveFile {

    /// "AUCT" in ASCII.
    private static final int MAGIC = 0x41554354;

    private static final int VERSION = 2;

    /// Far more than any real auction needs. It stops a damaged count from eating all the memory.
    private static final int MAX_COUNT = 1_000_000;

    private static final byte OPEN = 0;
    private static final byte SOLD = 1;
    private static final byte WITHDRAWN = 2;

    private SaveFile() {}

    public static Loaded load(Path path, Clock clock) {
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            return new Loaded.Found(read(in, clock));
        } catch (NoSuchFileException _) {
            return new Loaded.Missing();
        } catch (DamagedFileException e) {
            return new Loaded.Unreadable(path + " holds data no auction could have: " + e.getMessage());
        } catch (IOException e) {
            return new Loaded.Unreadable("could not read " + path + ": " + e.getMessage());
        }
    }

    public static void save(Auction auction, Path path) {
        var temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temporary)))) {
            write(auction, out);
        } catch (IOException e) {
            throw new UncheckedIOException("could not write " + temporary, e);
        }

        try {
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("could not replace " + path + " with " + temporary, e);
        }
    }

    private static void write(Auction auction, DataOutputStream out) throws IOException {
        out.writeInt(MAGIC);
        out.writeInt(VERSION);

        var bidders = new DynamicArray<Bidder>();
        for (var bidder : auction.bidders()) {
            bidders.add(bidder);
        }
        out.writeInt(bidders.size());
        for (var bidder : bidders) {
            var contact = bidder.contact();
            out.writeInt(bidder.id().value());
            out.writeUTF(contact.name());
            out.writeUTF(contact.address());
            out.writeUTF(contact.phone());
            out.writeUTF(contact.email());
        }

        var lots = new DynamicArray<Lot>();
        for (var lot : auction.lots()) {
            lots.add(lot);
        }
        out.writeInt(lots.size());
        for (var lot : lots) {
            writeLot(lot, out);
        }
    }

    private static void writeLot(Lot lot, DataOutputStream out) throws IOException {
        var details = lot.details();
        out.writeInt(lot.id().value());
        out.writeUTF(details.title());
        out.writeUTF(details.description());
        out.writeUTF(details.type());
        out.writeInt(details.year());
        out.writeLong(details.guidePence());
        var image = details.image();
        out.writeBoolean(image != null);
        if (image != null) {
            out.writeUTF(image.toString());
        }

        var bids = new DynamicArray<Bid>();
        for (var bid : lot.bidsInAcceptedOrder()) {
            bids.add(bid);
        }
        out.writeInt(bids.size());
        for (var bid : bids) {
            out.writeInt(bid.id().value());
            out.writeInt(bid.bidder().value());
            out.writeLong(bid.pence());
            writeInstant(bid.at(), out);
        }

        switch (lot.status()) {
            case LotStatus.Open _ -> out.writeByte(OPEN);
            case LotStatus.Sold sold -> {
                out.writeByte(SOLD);
                writeInstant(sold.at(), out);
            }
            case LotStatus.Withdrawn _ -> out.writeByte(WITHDRAWN);
        }
    }

    private static Auction read(DataInputStream in, Clock clock) throws IOException {
        if (in.readInt() != MAGIC) {
            throw new IOException("it is not an auction file");
        }
        var version = in.readInt();
        if (version != VERSION) {
            throw new IOException("it is format version " + version + ", and this build reads version " + VERSION);
        }

        var auction = new Auction(clock);
        var bidderCount = readCount(in, "bidders");
        for (int i = 0; i < bidderCount; i++) {
            var id = new BidderId(readId(in, "bidder"));
            var name = in.readUTF();
            var address = in.readUTF();
            var phone = in.readUTF();
            var email = in.readUTF();
            check(Contact.findProblem(name, address, phone, email), "bidder " + id.value());
            check(auction.restoreBidder(id, new Contact(name, address, phone, email)));
        }

        var bidIds = new IntHashTable<BidId>();
        var lotCount = readCount(in, "lots");
        for (int i = 0; i < lotCount; i++) {
            readLot(in, auction, bidIds);
        }

        if (in.read() != -1) {
            throw new DamagedFileException("it has data after the last lot");
        }
        return auction;
    }

    /// bidIds holds every bid id read so far, since an id can only be used once in the whole
    /// auction.
    private static void readLot(DataInputStream in, Auction auction, IntHashTable<BidId> bidIds) throws IOException {
        var id = new LotId(readId(in, "lot"));
        var title = in.readUTF();
        var description = in.readUTF();
        var type = in.readUTF();
        var year = in.readInt();
        var guidePence = in.readLong();
        var image = in.readBoolean() ? readLink(in) : null;
        check(LotDetails.findProblem(title, description, type, year, guidePence, image), "lot " + id.value());
        check(auction.restoreLot(id, new LotDetails(title, description, type, year, guidePence, image)));

        var bidCount = readCount(in, "bids on lot " + id.value());
        for (int i = 0; i < bidCount; i++) {
            var bidId = new BidId(readId(in, "bid"));
            if (bidIds.find(bidId.value()).isPresent()) {
                throw new DamagedFileException("bid " + bidId.value() + " appears twice");
            }
            bidIds.put(bidId.value(), bidId);

            var bidder = new BidderId(readId(in, "bidder"));
            var pence = in.readLong();
            if (pence < Bid.MIN_PENCE) {
                throw new DamagedFileException("bid " + bidId.value() + " is for " + pence + " pence");
            }
            var at = readInstant(in);
            check(auction.restoreBid(new Bid(bidId, id, bidder, pence, at)));
        }

        var status = in.readByte();
        switch (status) {
            case OPEN -> {}
            case SOLD -> check(auction.restoreSale(id, readInstant(in)));
            case WITHDRAWN -> check(auction.restoreWithdrawal(id));
            default ->
                throw new DamagedFileException(
                        "lot " + id.value() + " has status code " + status + ", expected 0, 1 or 2");
        }
    }

    private static void check(Optional<String> problem) throws DamagedFileException {
        if (problem.isPresent()) {
            throw new DamagedFileException(problem.orElseThrow());
        }
    }

    private static void check(Optional<String> problem, String what) throws DamagedFileException {
        if (problem.isPresent()) {
            throw new DamagedFileException(what + ": " + problem.orElseThrow());
        }
    }

    private static int readId(DataInputStream in, String what) throws IOException {
        var id = in.readInt();
        if (id < 1) {
            throw new DamagedFileException(what + " id " + id + " is below 1");
        }
        return id;
    }

    private static URI readLink(DataInputStream in) throws IOException {
        var text = in.readUTF();
        try {
            return new URI(text);
        } catch (URISyntaxException _) {
            throw new DamagedFileException("image link " + text + " isn't a valid address");
        }
    }

    private static int readCount(DataInputStream in, String what) throws IOException {
        var count = in.readInt();
        if (count < 0 || count > MAX_COUNT) {
            throw new DamagedFileException(
                    "the count of " + what + " must be from 0 to " + MAX_COUNT + ", got " + count);
        }
        return count;
    }

    private static void writeInstant(Instant instant, DataOutputStream out) throws IOException {
        out.writeLong(instant.getEpochSecond());
        out.writeInt(instant.getNano());
    }

    private static Instant readInstant(DataInputStream in) throws IOException {
        var seconds = in.readLong();
        var nanos = in.readInt();
        if (seconds < Instant.MIN.getEpochSecond()
                || seconds > Instant.MAX.getEpochSecond()
                || nanos < 0
                || nanos > 999_999_999) {
            throw new DamagedFileException("time " + seconds + "s " + nanos + "ns is out of range");
        }
        return Instant.ofEpochSecond(seconds, nanos);
    }

    /// The file was read, but holds something the auction could never have saved.
    private static final class DamagedFileException extends IOException {

        private static final long serialVersionUID = 1;

        DamagedFileException(String message) {
            super(message);
        }
    }
}
