package com.accessflow.repository;

import com.accessflow.model.NfcCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NfcCardRepository extends JpaRepository<NfcCard, Long> {

    Optional<NfcCard> findByCardUid(String cardUid);

    boolean existsByCardUid(String cardUid);

    Optional<NfcCard> findByUserId(Long userId);

    @Query("SELECT c FROM NfcCard c LEFT JOIN FETCH c.user WHERE c.cardUid = :cardUid")
    Optional<NfcCard> findByCardUidWithUser(@Param("cardUid") String cardUid);
}
