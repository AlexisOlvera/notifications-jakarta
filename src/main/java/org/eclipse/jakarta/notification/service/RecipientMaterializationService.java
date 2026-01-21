package org.eclipse.jakarta.notification.service;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import org.eclipse.jakarta.notification.domain.AudienceType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Service to materialize notification audiences into individual user IDs.
 * Expands groups to users at the moment of enqueuing.
 */
@Stateless
public class RecipientMaterializationService {

    private static final Logger LOG = Logger.getLogger(RecipientMaterializationService.class.getName());

    /**
     * Expands audiences to individual user IDs.
     * 
     * @param audiences List of audience entries (type + value)
     * @return Set of unique user IDs
     */
    public Set<String> materialize(List<AudienceEntry> audiences) {
        Set<String> userIds = new HashSet<>();

        for (AudienceEntry audience : audiences) {
            if (audience.type() == AudienceType.USER) {
                userIds.add(audience.value());
            } else if (audience.type() == AudienceType.GROUP) {
                // TODO: Integrate with your group/membership service
                // For now, stub that returns the group ID as a user
                Set<String> groupMembers = expandGroup(audience.value());
                userIds.addAll(groupMembers);
            }
        }

        LOG.info(() -> String.format("Materialized %d audiences to %d unique users",
                audiences.size(), userIds.size()));
        return userIds;
    }

    /**
     * Expands a group to its member user IDs.
     * 
     * TODO: Replace this stub with actual group lookup from your user/group
     * service.
     * 
     * @param groupId The group identifier
     * @return Set of user IDs in the group
     */
    private Set<String> expandGroup(String groupId) {
        LOG.warning(() -> String.format(
                "Group expansion not implemented. Returning stub data for group: %s", groupId));

        // STUB: In production, query your group membership table/service
        // Example: return groupMembershipRepository.findUserIdsByGroupId(groupId);

        // For testing, return a couple of dummy users
        return Set.of("user-" + groupId + "-1", "user-" + groupId + "-2");
    }

    /**
     * Audience entry for materialization.
     */
    public record AudienceEntry(AudienceType type, String value) {
    }
}
