package dev.jack.auction;

import dev.jack.algorithms.MergeSort;
import dev.jack.structures.DynamicArray;
import dev.jack.structures.IntHashTable;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

/// The auction itself: lots, bidders, and the rules for bidding, selling and withdrawing.
///
/// Lots, bidders and bids are kept in hash tables by id, so opening one or following a bid to one
/// is a lookup, not a search. A withdrawn lot stays so it still shows in bidders' histories. A
/// withdrawn bid is removed.
///
/// Every bid is in its lot's list and its bidder's list, which keep the order the screens show.
/// The bid table is an index over those lists. Only this class writes any of the three, and
/// placeBid, withdrawBid and restoreBid always update all of them together. Each change makes all
/// its checks before writing anything, so a refusal leaves nothing half done. It all runs on the
/// JavaFX thread, so nothing needs locking.
public final class Auction {

    private final Clock clock;
    private final IntHashTable<Lot> lots = new IntHashTable<>();
    private final IntHashTable<Bidder> bidders = new IntHashTable<>();
    private final IntHashTable<Bid> bids = new IntHashTable<>();
    private int nextLotId = 1;
    private int nextBidderId = 1;
    private int nextBidId = 1;

    public Auction(Clock clock) {
        this.clock = clock;
    }

    public Lot addLot(LotDetails details) {
        var lot = new Lot(new LotId(nextLotId), details);
        nextLotId += 1;
        lots.put(lot.id().value(), lot);
        return lot;
    }

    public Lot lot(LotId id) {
        return lots.find(id.value()).orElseThrow(() -> new IllegalArgumentException("no lot has id " + id.value()));
    }

    public void editLot(LotId id, LotDetails details) {
        lot(id).edit(details);
    }

    public Bidder addBidder(Contact contact) {
        var bidder = new Bidder(new BidderId(nextBidderId), contact);
        nextBidderId += 1;
        bidders.put(bidder.id().value(), bidder);
        return bidder;
    }

    public Bidder bidder(BidderId id) {
        return bidders.find(id.value())
                .orElseThrow(() -> new IllegalArgumentException("no bidder has id " + id.value()));
    }

    public void editBidder(BidderId id, Contact contact) {
        bidder(id).edit(contact);
    }

    public Outcome placeBid(LotId lotId, BidderId bidderId, long pence) {
        var lot = lot(lotId);
        var bidder = bidder(bidderId);
        var refusal = lot.refusalForBid(pence);
        if (refusal.isPresent()) {
            return new Outcome.Refused(refusal.orElseThrow());
        }

        var bid = new Bid(new BidId(nextBidId), lotId, bidderId, pence, clock.instant());
        nextBidId += 1;
        lot.addBid(bid);
        bidder.addBid(bid);
        bids.put(bid.id().value(), bid);
        return new Outcome.Applied();
    }

    /// Sells to the highest bidder.
    public Outcome sell(LotId id) {
        return outcome(lot(id).sell(clock.instant()));
    }

    public Outcome withdrawLot(LotId id) {
        return outcome(lot(id).withdraw());
    }

    public Outcome withdrawBid(BidId id) {
        var bid = bids.find(id.value())
                .orElseThrow(() ->
                        new IllegalArgumentException("no bid has id " + id.value() + ", it may already be withdrawn"));
        var lot = lot(bid.lot());
        var bidder = bidder(bid.bidder());
        var closed = lot.refusalWhileClosed();
        if (closed.isPresent()) {
            return new Outcome.Refused(closed.orElseThrow());
        }

        // The table had the bid, so both lists must too. If one doesn't, they've drifted apart.
        if (!lot.removeBid(id)) {
            throw new IllegalStateException("bid " + id.value() + " is in the bid table but not on lot "
                    + bid.lot().value());
        }
        if (!bidder.removeBid(id)) {
            throw new IllegalStateException("bid " + id.value() + " was on lot "
                    + bid.lot().value() + " but not in bidder " + bid.bidder().value() + "'s list");
        }
        bids.remove(id.value());
        return new Outcome.Applied();
    }

    /// Searches every lot, sold or not, then merge sorts the matches.
    public Lot[] searchLots(LotQuery query, LotOrder order) {
        var matches = new DynamicArray<Lot>();
        for (var lot : lots) {
            if (query.matches(lot.details())) {
                matches.add(lot);
            }
        }

        var sorted = matches.toArray(Lot[]::new);
        MergeSort.sort(sorted, order.comparator());
        return sorted;
    }

    public Bidder[] searchBidders(BidderQuery query, BidderOrder order) {
        var matches = new DynamicArray<Bidder>();
        for (var bidder : bidders) {
            if (query.matches(bidder.contact())) {
                matches.add(bidder);
            }
        }

        var sorted = matches.toArray(Bidder[]::new);
        MergeSort.sort(sorted, order.comparator());
        return sorted;
    }

    Iterable<Lot> lots() {
        return lots;
    }

    Iterable<Bidder> bidders() {
        return bidders;
    }

    // SaveFile uses the restore methods to rebuild a saved auction with its original ids and
    // times. Each returns what's wrong if the file holds something the normal methods could never
    // have produced.

    Optional<String> restoreBidder(BidderId id, Contact contact) {
        if (bidders.find(id.value()).isPresent()) {
            return Optional.of("bidder " + id.value() + " appears twice");
        }

        bidders.put(id.value(), new Bidder(id, contact));
        nextBidderId = Math.max(nextBidderId, id.value() + 1);
        return Optional.empty();
    }

    Optional<String> restoreLot(LotId id, LotDetails details) {
        if (lots.find(id.value()).isPresent()) {
            return Optional.of("lot " + id.value() + " appears twice");
        }

        lots.put(id.value(), new Lot(id, details));
        nextLotId = Math.max(nextLotId, id.value() + 1);
        return Optional.empty();
    }

    /// Bids have to come back in the order they were accepted.
    Optional<String> restoreBid(Bid bid) {
        if (bids.find(bid.id().value()).isPresent()) {
            return Optional.of("bid " + bid.id().value() + " appears twice");
        }
        var lot = lot(bid.lot());
        var bidder = bidders.find(bid.bidder().value());
        if (bidder.isEmpty()) {
            return Optional.of("bid " + bid.id().value() + " is from bidder "
                    + bid.bidder().value() + ", who isn't in the file");
        }
        var refusal = lot.refusalForBid(bid.pence());
        if (refusal.isPresent()) {
            return Optional.of("bid " + bid.id().value() + " on lot "
                    + bid.lot().value() + " would be refused: " + describe(refusal.orElseThrow()));
        }

        lot.addBid(bid);
        bidder.orElseThrow().addBid(bid);
        bids.put(bid.id().value(), bid);
        nextBidId = Math.max(nextBidId, bid.id().value() + 1);
        return Optional.empty();
    }

    Optional<String> restoreSale(LotId id, Instant at) {
        return lot(id).sell(at).map(refusal -> "lot " + id.value() + " can't have been sold: " + describe(refusal));
    }

    Optional<String> restoreWithdrawal(LotId id) {
        return lot(id).withdraw()
                .map(refusal -> "lot " + id.value() + " can't have been withdrawn: " + describe(refusal));
    }

    private static Outcome outcome(Optional<Refusal> refusal) {
        return refusal.<Outcome>map(Outcome.Refused::new).orElseGet(Outcome.Applied::new);
    }

    /// For damaged file messages, like "bid not above highest".
    private static String describe(Refusal refusal) {
        return refusal.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
