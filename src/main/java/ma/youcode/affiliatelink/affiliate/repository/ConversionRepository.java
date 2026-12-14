package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.model.entity.Conversion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ConversionRepository extends JpaRepository<Conversion, Long> {

    Optional<Conversion> findByClickIdAndOrderId(UUID clickId, String orderId);
}
