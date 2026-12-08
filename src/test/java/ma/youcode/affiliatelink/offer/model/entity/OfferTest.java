package ma.youcode.affiliatelink.offer.model.entity;

import ma.youcode.affiliatelink.common.exception.OfferHasActiveCampaignException;
import ma.youcode.affiliatelink.common.enums.Niche;
import ma.youcode.affiliatelink.common.exception.BusinessRuleException;
import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.model.enums.PayoutModel;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class OfferTest {

    private static final LocalDate TODAY = LocalDate.of(2025, 6, 1);

    @Test
    void constructor_shouldInitializeFields() {

        // Act
        Offer offer = new Offer(1L, "Summer Sale", "Big discounts", "https://shop.com", Niche.TECH);

        // Assert
        assertEquals(1L, offer.getAdvertiserId());
        assertEquals("Summer Sale", offer.getTitle());
        assertEquals("Big discounts", offer.getDescription());
        assertEquals("https://shop.com", offer.getLandingUrl());
        assertEquals(Niche.TECH, offer.getNiche());
        assertNull(offer.getCreatedAt());
        assertTrue(offer.getCampaigns().isEmpty());
        assertTrue(offer.getTags().isEmpty());
    }

    @Test
    void onCreate_shouldSetCreatedAt() {

        // Arrange
        Offer offer = newOffer();
        assertNull(offer.getCreatedAt());

        // Act
        offer.onCreate();

        // Assert
        assertNotNull(offer.getCreatedAt());
    }

    @Test
    void update_shouldReplaceAllFields() {

        // Arrange
        Offer offer = newOffer();

        // Act
        offer.update("Winter Sale", "New description", "https://new-shop.com", Niche.GAMING);

        // Assert
        assertEquals("Winter Sale", offer.getTitle());
        assertEquals("New description", offer.getDescription());
        assertEquals("https://new-shop.com", offer.getLandingUrl());
        assertEquals(Niche.GAMING, offer.getNiche());
        assertEquals(1L, offer.getAdvertiserId());
    }

    @Test
    void replaceTags_shouldClearAndAddNewTags() {

        // Arrange
        Offer offer = newOffer();
        offer.replaceTags(Set.of(new Tag("old")));

        // Act
        offer.replaceTags(Set.of(new Tag("java"), new Tag("spring")));

        // Assert
        assertEquals(Set.of(new Tag("java"), new Tag("spring")), offer.getTags());
    }

    @Test
    void replaceTags_shouldEmptyTags_whenSetIsEmpty() {

        // Arrange
        Offer offer = newOffer();
        offer.replaceTags(Set.of(new Tag("java")));

        // Act
        offer.replaceTags(Set.of());

        // Assert
        assertTrue(offer.getTags().isEmpty());
    }

    @Test
    void addCampaign_shouldAddCampaignAndLinkOffer() {

        // Arrange
        Offer offer = newOffer();
        Campaign campaign = newCampaign("Campaign A");

        // Act
        offer.addCampaign(campaign);

        // Assert
        assertEquals(List.of(campaign), offer.getCampaigns());
        assertSame(offer, campaign.getOffer());
    }

    @Test
    void activateCampaign_shouldActivateCampaign_whenDraft() {

        // Arrange
        Offer offer = newOffer();
        Campaign campaign = newCampaign("Campaign A");
        offer.addCampaign(campaign);

        // Act
        offer.activateCampaign(campaign, TODAY);

        // Assert
        assertEquals(CampaignStatus.ACTIVE, campaign.getStatus());
    }

    @Test
    void activateCampaign_shouldThrow_whenOfferAlreadyHasActiveCampaign() {

        // Arrange
        Offer offer = newOffer();
        Campaign first = newCampaign("Campaign A");
        Campaign second = newCampaign("Campaign B");
        offer.addCampaign(first);
        offer.addCampaign(second);
        offer.activateCampaign(first, TODAY);

        // Act & Assert
        assertThrows(OfferHasActiveCampaignException.class,
                () -> offer.activateCampaign(second, TODAY));
        assertEquals(CampaignStatus.ACTIVE, first.getStatus());
        assertEquals(CampaignStatus.DRAFT, second.getStatus());
    }

    @Test
    void activateCampaign_shouldThrow_whenCampaignBelongsToAnotherOffer() {

        // Arrange
        Offer offer = newOffer();
        Offer otherOffer = newOffer();
        Campaign campaign = newCampaign("Campaign A");
        otherOffer.addCampaign(campaign);

        // Act
        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> offer.activateCampaign(campaign, TODAY)
        );

        // Assert
        assertEquals("The campaign does not belong to this offer", exception.getMessage());
        assertEquals(CampaignStatus.DRAFT, campaign.getStatus());
    }

    @Test
    void getCampaigns_shouldReturnUnmodifiableList() {

        // Arrange
        Offer offer = newOffer();
        List<Campaign> campaigns = offer.getCampaigns();

        // Act & Assert
        assertThrows(
                UnsupportedOperationException.class,
                () -> campaigns.add(newCampaign("Campaign A"))
        );
    }

    @Test
    void getTags_shouldReturnUnmodifiableSet() {

        // Arrange
        Offer offer = newOffer();
        Set<Tag> tags = offer.getTags();

        // Act & Assert
        assertThrows(
                UnsupportedOperationException.class,
                () -> tags.add(new Tag("java"))
        );
    }

    private static Offer newOffer() {
        return new Offer(1L, "Summer Sale", "Big discounts", "https://shop.com", Niche.TECH);
    }

    private static Campaign newCampaign(String name) {
        return new Campaign(
                name,
                TODAY,
                TODAY.plusDays(30),
                BigDecimal.valueOf(1000),
                PayoutModel.CPC,
                BigDecimal.valueOf(2)
        );
    }
}
