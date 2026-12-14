package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.request.PostbackRequestDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;

public interface PostbackService {

    PostbackResult declareConversion(PostbackRequestDTO dto);
}
