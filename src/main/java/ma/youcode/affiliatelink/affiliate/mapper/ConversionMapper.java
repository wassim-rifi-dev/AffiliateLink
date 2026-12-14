package ma.youcode.affiliatelink.affiliate.mapper;

import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResponseDTO;
import ma.youcode.affiliatelink.affiliate.model.entity.Conversion;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ConversionMapper {

    ConversionResponseDTO toResponseDTO(Conversion conversion);
}
