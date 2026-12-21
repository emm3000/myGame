package com.emm.mygame.backend.placement.domain;

public abstract sealed class PlacementException extends RuntimeException
    permits InvalidPlacementAnswersException,
        PlacementAlreadyTakenException,
        PlacementBandNotAskedException,
        PlacementNotOfferedException {}
