package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.application.ports.out.RecipeRatingPort;
import cz.pulec.doma.domain.model.NotFoundException;
import cz.pulec.doma.domain.model.Rating;
import java.util.Optional;
import java.util.UUID;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RecipeRatingPersistenceAdapter implements RecipeRatingPort {

	@NonNull
	private final RecipeRatingRepository repository;

	@Override
	public void save(@NonNull UUID recipeId, @NonNull UUID userId, int stars) {
		try {
			repository.save(recipeId, userId, stars);
		} catch (DataIntegrityViolationException e) {
			// The recipe was deleted at the same moment. Accounts are never deleted and the stars are validated.
			throw new NotFoundException();
		}
	}

	@Override
	public Rating find(@NonNull UUID recipeId, @NonNull UUID userId) {
		var totals = repository.findTotals(recipeId, userId);
		return new Rating(totals.getCount(), Optional.ofNullable(totals.getAverage()),
				Optional.ofNullable(totals.getOwn()));
	}

}
