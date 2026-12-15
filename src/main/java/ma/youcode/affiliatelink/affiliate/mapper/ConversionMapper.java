package ma.youcode.affiliatelink.affiliate.mapper;

import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResponseDTO;
import ma.youcode.affiliatelink.affiliate.model.entity.Commission;
import ma.youcode.affiliatelink.affiliate.model.entity.Conversion;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = CommissionMapper.class)
public interface ConversionMapper {

    @Mapping(target = "id", source = "conversion.id")
    @Mapping(target = "clickId", source = "conversion.clickId")
    @Mapping(target = "campaignId", source = "conversion.campaignId")
    @Mapping(target = "publisherId", source = "conversion.publisherId")
    @Mapping(target = "amount", source = "conversion.amount")
    @Mapping(target = "createdAt", source = "conversion.createdAt")
    @Mapping(target = "commission", source = "commission")
    ConversionResponseDTO toResponseDTO(Conversion conversion, Commission commission);
}
