package dev.jack.auction;

/// Whether a change to the auction went through. A refused change leaves everything as it was.
public sealed interface Outcome {

    record Applied() implements Outcome {}

    record Refused(Refusal reason) implements Outcome {}
}
