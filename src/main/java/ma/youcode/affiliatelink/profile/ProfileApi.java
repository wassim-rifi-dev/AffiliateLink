package ma.youcode.affiliatelink.profile;

import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.profile.service.AdvertiserService;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class ProfileApi {
    private final AdvertiserService advertiserService;

    public boolean advertiserExists(Long id) {
        return advertiserService.advertiserExists(id);
    }

    public boolean isActiveAdvertiser(Long id) {
        return advertiserService.isActiveAdvertiser(id);
    }
}
