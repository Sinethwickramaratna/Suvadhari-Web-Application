package com.suvadhari.familyapi.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.suvadhari.familyapi.entity.FamilyGroup;
import com.suvadhari.familyapi.model.AccessRole;
import com.suvadhari.familyapi.model.FamilyGroupStatus;
import com.suvadhari.familyapi.model.MemberStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FamilyGroupRepository extends JpaRepository<FamilyGroup, UUID> {

    /**
     * Row lock on the network (SELECT ... FOR UPDATE). Every change to a network's members or
     * relationships takes it first, so the validations (cycles, parent limits, duplicates) cannot be
     * raced by a concurrent change to the same network. Different networks never wait on each other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from FamilyGroup g where g.id = :id")
    Optional<FamilyGroup> lockById(@Param("id") UUID id);

    /** Networks the user is a linked member of. Archived ones are only listed for their owner; deleted ones never. */
    @Query("""
            select new com.suvadhari.familyapi.repository.GroupMembership(g, m.id, m.accessRole)
              from FamilyMember m
              join FamilyGroup g on g.id = m.familyGroupId
             where m.userId = :userId
               and m.status = :activeMember
               and (g.status = :activeGroup or (g.status = :archivedGroup and m.accessRole = :owner))
             order by g.createdAt
            """)
    List<GroupMembership> findMemberships(@Param("userId") UUID userId,
                                          @Param("activeMember") MemberStatus activeMember,
                                          @Param("activeGroup") FamilyGroupStatus activeGroup,
                                          @Param("archivedGroup") FamilyGroupStatus archivedGroup,
                                          @Param("owner") AccessRole owner);

    default List<GroupMembership> findMemberships(UUID userId) {
        return findMemberships(userId, MemberStatus.ACTIVE, FamilyGroupStatus.ACTIVE, FamilyGroupStatus.ARCHIVED, AccessRole.OWNER);
    }

    @Query("""
            select count(g)
              from FamilyMember m
              join FamilyGroup g on g.id = m.familyGroupId
             where m.userId = :userId
               and m.accessRole = :owner
               and m.status = :activeMember
               and g.status = :activeGroup
            """)
    long countOwnedActive(@Param("userId") UUID userId, @Param("owner") AccessRole owner,
                          @Param("activeMember") MemberStatus activeMember,
                          @Param("activeGroup") FamilyGroupStatus activeGroup);

    default long countOwnedActive(UUID userId) {
        return countOwnedActive(userId, AccessRole.OWNER, MemberStatus.ACTIVE, FamilyGroupStatus.ACTIVE);
    }
}
