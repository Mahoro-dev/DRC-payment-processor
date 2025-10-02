package com.comza.payer.repo;

import com.comza.payer.entity.CreditsEntity;
import javax.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
public interface CreditsRepo extends JpaRepository<CreditsEntity, Long> {
    @Query(value = "SELECT * FROM subscriber_advance  WHERE msisdn = :msisdn AND advance_datetime <=:last_processed_date_time AND payment_status IN(1,0,101) order by advance_datetime DESC",nativeQuery = true)
    List<CreditsEntity> findCreditByMsisdn(@Param("msisdn") String msisdn, @Param("last_processed_date_time") Date lastProcessedDateTime);










}
