package ma.youcode.affiliatelink.affiliate.mapper;

import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResponseDTO;
import ma.youcode.affiliatelink.affiliate.model.entity.Participation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ParticipationMapper {

    @Mapping(target = "affiliateLink", source = "affiliateLink")
    ParticipationResponseDTO toResponseDTO(Participation participation, String affiliateLink);
}
