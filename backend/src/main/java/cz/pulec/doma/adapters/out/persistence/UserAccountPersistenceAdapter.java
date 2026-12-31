package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.adapters.out.persistence.mapper.UserAccountMapper;
import cz.pulec.doma.application.ports.out.UserAccountPort;
import cz.pulec.doma.domain.model.SignInRejectedException;
import cz.pulec.doma.domain.model.UserAccount;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
public class UserAccountPersistenceAdapter implements UserAccountPort {

	private final UserAccountRepository repository;
	private final UserAccountMapper mapper;

	UserAccountPersistenceAdapter(UserAccountRepository repository, UserAccountMapper mapper) {
		this.repository = Objects.requireNonNull(repository, "repository");
		this.mapper = Objects.requireNonNull(mapper, "mapper");
	}

	@Override
	public Optional<UserAccount> findById(UUID id) {
		return repository.findById(Objects.requireNonNull(id, "id")).map(mapper::toDomain);
	}

	@Override
	public Optional<UserAccount> findByEmail(String email) {
		return repository.findByEmail(Objects.requireNonNull(email, "email")).map(mapper::toDomain);
	}

	@Override
	public Optional<UserAccount> findByGoogleSubject(String googleSubject) {
		return repository.findByGoogleSubject(Objects.requireNonNull(googleSubject, "googleSubject"))
				.map(mapper::toDomain);
	}

	@Override
	public void save(UserAccount account) {
		Objects.requireNonNull(account, "account");
		try {
			// Flushing reveals a conflict here and not only when the transaction ends.
			repository.saveAndFlush(mapper.toEntity(account));
		} catch (DataIntegrityViolationException e) {
			if (isUniqueConflict(e)) {
				throw new SignInRejectedException("Another account already has this e-mail or Google account.", e);
			}
			throw e;
		}
	}

	private static boolean isUniqueConflict(DataIntegrityViolationException exception) {
		return exception.getCause() instanceof ConstraintViolationException violation
				&& violation.getKind() == ConstraintKind.UNIQUE;
	}

}
