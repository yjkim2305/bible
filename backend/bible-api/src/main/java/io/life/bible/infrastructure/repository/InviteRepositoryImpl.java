package io.life.bible.infrastructure.repository;

import io.life.bible.application.repository.InviteRepository;
import io.life.bible.common.exception.BusinessException;
import io.life.bible.common.exception.ErrorCode;
import io.life.bible.domain.Invite;
import io.life.bible.infrastructure.entity.InviteEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class InviteRepositoryImpl implements InviteRepository {

    private final InviteJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Invite> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHash(tokenHash).map(InviteRepositoryImpl::toDomain);
    }

    /** 호출자의 트랜잭션 안에서 잠금이 유지되어야 하므로 MANDATORY. */
    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public Optional<Invite> findByTokenHashForUpdate(String tokenHash) {
        return jpaRepository.findByTokenHashForUpdate(tokenHash).map(InviteRepositoryImpl::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Invite> findById(Long id) {
        return jpaRepository.findById(id).map(InviteRepositoryImpl::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Invite> findAll() {
        return jpaRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
                .map(InviteRepositoryImpl::toDomain).toList();
    }

    @Override
    @Transactional
    public Invite save(Invite invite) {
        if (invite.id() == null) {
            return toDomain(jpaRepository.save(InviteEntity.create(invite.tokenHash(), invite.purpose(),
                    invite.targetUserId(), invite.memo(), invite.maxUses(), invite.expiresAt(),
                    invite.createdBy(), invite.createdAt())));
        }
        InviteEntity entity = jpaRepository.findById(invite.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "없는 초대입니다."));
        entity.update(invite.usedCount(), invite.revoked());
        return toDomain(entity);
    }

    private static Invite toDomain(InviteEntity e) {
        return new Invite(e.getId(), e.getTokenHash(), e.getPurpose(), e.getTargetUserId(), e.getMemo(),
                e.getMaxUses(), e.getUsedCount(), e.getExpiresAt(), e.isRevoked(), e.getCreatedBy(),
                e.getCreatedAt());
    }
}
