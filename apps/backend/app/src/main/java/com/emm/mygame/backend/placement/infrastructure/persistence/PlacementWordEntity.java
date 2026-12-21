package com.emm.mygame.backend.placement.infrastructure.persistence;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "placement_words")
class PlacementWordEntity implements Persistable<PlacementWordId> {

  @EmbeddedId private PlacementWordId id;
  private String wordId;

  protected PlacementWordEntity() {}

  PlacementWordEntity(PlacementWordId id, String wordId) {
    this.id = id;
    this.wordId = wordId;
  }

  @Override
  public PlacementWordId getId() {
    return id;
  }

  @Override
  public boolean isNew() {
    return true;
  }

  String wordId() {
    return wordId;
  }
}
