package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.placement.domain.AskingPlacement;
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.OfferedPlacement;
import com.emm.mygame.backend.placement.domain.PlacementView;
import java.util.List;

sealed interface PlacementResponse
    permits OfferedPlacementResponse, AskingPlacementResponse, ClosedPlacementResponse {

  static PlacementResponse of(PlacementView view) {
    return switch (view) {
      case OfferedPlacement() -> new OfferedPlacementResponse("offered");
      case AskingPlacement asking -> AskingPlacementResponse.of(asking);
      case ClosedPlacement() -> new ClosedPlacementResponse("closed", List.of());
    };
  }
}
