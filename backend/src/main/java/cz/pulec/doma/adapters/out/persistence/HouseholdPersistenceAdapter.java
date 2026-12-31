package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.adapters.out.persistence.mapper.HouseholdMapper;
import cz.pulec.doma.application.ports.out.HouseholdPort;
import cz.pulec.doma.domain.model.AlreadyInHouseholdException;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.EmailAlreadyUsedException;
import cz.pulec.doma.domain.model.Household;
import cz.pulec.doma.domain.model.Invitation;
import cz.pulec.doma.domain.model.LastAdministratorException;
import cz.pulec.doma.domain.model.Membership;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.OptimisticLockException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

@Component
public class HouseholdPersistenceAdapter implements HouseholdPort {

	/** The name PostgreSQL gave to the unique {@code member.user_id}. */
	private static final String ONE_HOUSEHOLD_PER_ACCOUNT = "member_user_id_key";

	/** The name PostgreSQL gave to the unique {@code member (household_id, email)}. */
	private static final String ONE_MEMBER_PER_EMAIL = "member_household_id_email_key";

	private final HouseholdRepository repository;
	private final HouseholdMapper mapper;
	private final EntityManager entityManager;

	HouseholdPersistenceAdapter(HouseholdRepository repository, HouseholdMapper mapper, EntityManager entityManager) {
		this.repository = Objects.requireNonNull(repository, "repository");
		this.mapper = Objects.requireNonNull(mapper, "mapper");
		this.entityManager = Objects.requireNonNull(entityManager, "entityManager");
	}

	@Override
	public Optional<Household> findById(UUID id) {
		return repository.findById(Objects.requireNonNull(id, "id")).map(mapper::toDomain);
	}

	@Override
	public Optional<Household> findByInvitation(UUID invitationId) {
		return repository.findByMemberId(Objects.requireNonNull(invitationId, "invitationId")).map(mapper::toDomain);
	}

	@Override
	public Optional<Membership> findMembership(UUID userId) {
		return repository.findMembership(Objects.requireNonNull(userId, "userId")).map(mapper::toDomain);
	}

	@Override
	public List<Invitation> findPendingInvitations(String email) {
		return repository.findPendingInvitations(Objects.requireNonNull(email, "email"));
	}

	@Override
	public void save(Household household) {
		Objects.requireNonNull(household, "household");
		var entity = mapper.toEntity(household);
		repository.findById(household.id()).ifPresent(stored -> {
			if (!household.keepsAdministratorsOf(mapper.toDomain(stored))) {
				increaseVersion(stored);
			}
			copyVersions(stored, entity);
		});
		try {
			// Flushing reveals a conflict here and not only when the transaction ends.
			repository.saveAndFlush(entity);
		} catch (DataIntegrityViolationException e) {
			if (violates(e, ONE_HOUSEHOLD_PER_ACCOUNT)) {
				throw new AlreadyInHouseholdException(e);
			}
			if (violates(e, ONE_MEMBER_PER_EMAIL)) {
				throw new EmailAlreadyUsedException(e);
			}
			throw e;
		} catch (OptimisticLockingFailureException e) {
			throw new ConcurrentChangeException(e);
		}
	}

	/** An added member has no version yet. */
	private static void copyVersions(HouseholdEntity stored, HouseholdEntity entity) {
		entity.setVersion(stored.getVersion());
		var memberVersions = stored.getMembers().stream()
				.collect(Collectors.toMap(MemberEntity::getId, MemberEntity::getVersion));
		entity.getMembers().forEach(member -> member.setVersion(memberVersions.get(member.getId())));
	}

	/** Refuses the change when the household has lost another administrator since it was loaded. */
	private void increaseVersion(HouseholdEntity stored) {
		try {
			entityManager.lock(stored, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
		} catch (OptimisticLockException e) {
			throw new LastAdministratorException(e);
		}
	}

	private static boolean violates(DataIntegrityViolationException exception, String constraintName) {
		return exception.getCause() instanceof ConstraintViolationException violation
				&& constraintName.equals(violation.getConstraintName());
	}

}
