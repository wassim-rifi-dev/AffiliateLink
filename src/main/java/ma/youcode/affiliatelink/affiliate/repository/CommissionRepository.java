package ma.youcode.affiliatelink.affiliate.repository;

import jakarta.persistence.LockModeType;
import ma.youcode.affiliatelink.affiliate.model.entity.Commission;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface CommissionRepository extends JpaRepository<Commission, Long> {

    Optional<Commission> findByConversionId(Long conversionId);

    /** Locks the commission so it cannot be approved and refused at the same time (budget released twice). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commission c where c.id = :id")
    Optional<Commission> findByIdForUpdate(@Param("id") Long id);

    Page<Commission> findByAdvertiserId(Long advertiserId, Pageable pageable);

    Page<Commission> findByAdvertiserIdAndStatus(Long advertiserId, CommissionStatus status, Pageable pageable);

    Page<Commission> findByPublisherId(Long publisherId, Pageable pageable);

    Page<Commission> findByPublisherIdAndStatus(Long publisherId, CommissionStatus status, Pageable pageable);

    @Query("select coalesce(sum(c.amount), 0) from Commission c where c.publisherId = :publisherId and c.status = :status")
    BigDecimal sumAmountByPublisherIdAndStatus(@Param("publisherId") Long publisherId,
                                               @Param("status") CommissionStatus status);
}
