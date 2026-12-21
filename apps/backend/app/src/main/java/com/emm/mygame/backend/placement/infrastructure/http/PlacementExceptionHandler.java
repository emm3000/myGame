package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.placement.domain.InvalidPlacementAnswersException;
import com.emm.mygame.backend.placement.domain.PlacementAlreadyTakenException;
import com.emm.mygame.backend.placement.domain.PlacementBandNotAskedException;
import com.emm.mygame.backend.placement.domain.PlacementException;
import com.emm.mygame.backend.placement.domain.PlacementNotOfferedException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class PlacementExceptionHandler {

  @ExceptionHandler
  ResponseEntity<Void> refuse(PlacementException refusal) {
    return switch (refusal) {
      case PlacementAlreadyTakenException _,
          PlacementBandNotAskedException _,
          PlacementNotOfferedException _ ->
          ResponseEntity.status(HttpStatus.CONFLICT).build();
      case InvalidPlacementAnswersException _ -> ResponseEntity.badRequest().build();
    };
  }
}
