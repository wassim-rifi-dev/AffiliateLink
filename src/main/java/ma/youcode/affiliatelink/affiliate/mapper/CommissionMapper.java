package ma.youcode.affiliatelink.affiliate.mapper;

import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResponseDTO;
import ma.youcode.affiliatelink.affiliate.model.entity.Commission;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CommissionMapper {

    CommissionResponseDTO toResponseDTO(Commission commission);
}
