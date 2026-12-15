package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResponseDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.EarningsResponseDTO;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionDecision;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CommissionService {

    /** EN_ATTENTE -> VALIDEE, by the advertiser owning the campaign. The amount stays charged to the budget. */
    CommissionResponseDTO approve(Long commissionId);

    /** EN_ATTENTE -> REFUSEE with a reason, by the advertiser owning the campaign. The amount is given back. */
    CommissionResponseDTO reject(Long commissionId, String reason);

    /** Applies the advertiser's decision: VALIDER -> approve, REFUSER -> reject (reason required). */
    CommissionResponseDTO review(Long commissionId, CommissionDecision decision, String reason);

    /** Advertiser: commissions of their campaigns. Publisher: their own commissions. */
    Page<CommissionResponseDTO> getMyCommissions(CommissionStatus status, Pageable pageable);

    /** Publisher earnings: sum of VALIDEE commissions (EN_ATTENTE shown apart). */
    EarningsResponseDTO getMyEarnings();
}
