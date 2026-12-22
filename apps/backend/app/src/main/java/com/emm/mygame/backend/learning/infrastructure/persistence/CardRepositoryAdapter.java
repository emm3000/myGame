package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class CardRepositoryAdapter implements CardRepository {

  private final CardJpaRepository cards;

  CardRepositoryAdapter(CardJpaRepository cards) {
    this.cards = cards;
  }

  @Override
  public List<HeldCard> findCards(PlayerId playerId) {
    return cards.findByIdPlayerId(playerId.value()).stream()
        .map(CardMapper::toDomain)
        .sorted(Comparator.comparing(HeldCard::wordId))
        .toList();
  }

  @Override
  @Transactional
  public void saveAll(PlayerId playerId, List<HeldCard> held) {
    List<CardColumns> rows = held.stream().map(HeldCard::card).map(CardColumns::of).toList();
    cards.saveAll(
        playerId.value(),
        held.stream().map(HeldCard::wordId).toArray(String[]::new),
        rows.stream().map(CardColumns::stateLabel).toArray(String[]::new),
        rows.stream().map(CardColumns::step).toArray(Integer[]::new),
        rows.stream().map(CardColumns::stability).toArray(Double[]::new),
        rows.stream().map(CardColumns::difficulty).toArray(Double[]::new),
        rows.stream().map(CardColumns::lastReviewAt).toArray(Instant[]::new),
        rows.stream().map(CardColumns::lastRatingLabel).toArray(String[]::new),
        rows.stream().map(CardColumns::enteredAt).toArray(Instant[]::new),
        rows.stream().map(CardColumns::isRetained).toArray(Boolean[]::new));
  }
}
