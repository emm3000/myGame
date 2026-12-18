package com.emm.mygame.fixtures.infrastructure;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "unmigrated")
public class UnmigratedEntity {

  @Id private Long id;

  protected UnmigratedEntity() {}
}
