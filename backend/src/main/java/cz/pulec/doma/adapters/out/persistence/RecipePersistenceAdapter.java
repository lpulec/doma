package cz.pulec.doma.adapters.out.persistence;

import cz.pulec.doma.adapters.out.persistence.mapper.RecipeMapper;
import cz.pulec.doma.application.ports.out.RecipePort;
import cz.pulec.doma.domain.model.Ingredient;
import cz.pulec.doma.domain.model.ConcurrentChangeException;
import cz.pulec.doma.domain.model.Difficulty;
import cz.pulec.doma.domain.model.Rating;
import cz.pulec.doma.domain.model.Recipe;
import cz.pulec.doma.domain.model.RecipeDetails;
import cz.pulec.doma.domain.model.RecipeOrder;
import cz.pulec.doma.domain.model.RecipePage;
import cz.pulec.doma.domain.model.RecipeSummary;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RecipePersistenceAdapter implements RecipePort {

	@NonNull
	private final RecipeRepository repository;
	@NonNull
	private final RecipeMapper mapper;
	@NonNull
	private final LabelRepository labelRepository;

	@Override
	public void save(@NonNull Recipe recipe) {
		try {
			write(recipe);
			// Flushing reveals a conflict here and not only when the transaction ends.
			repository.flush();
		} catch (OptimisticLockingFailureException e) {
			throw new ConcurrentChangeException(e);
		}
	}

	private void write(Recipe recipe) {
		// A saved recipe is changed in place, so that its version guards against simultaneous changes.
		var entity = repository.findById(recipe.id()).map(saved -> {
			mapper.updateEntity(recipe, saved);
			return saved;
		}).orElseGet(() -> repository.save(mapper.toEntity(recipe)));
		linkLabels(entity, recipe);
	}

	/** The labels are already stored, the recipe only refers to them. Unchanged links are not touched. */
	private void linkLabels(RecipeEntity entity, Recipe recipe) {
		var keys = recipe.details().labels().stream().map(RecipeDetails::labelKey).toList();
		var labels = labelRepository.findByHouseholdIdAndNameKeyIn(recipe.householdId(), keys);
		entity.getLabels().retainAll(labels);
		entity.getLabels().addAll(labels);
	}

	@Override
	public Optional<Recipe> findById(@NonNull UUID householdId, @NonNull UUID recipeId) {
		return repository.findByHouseholdIdAndId(householdId, recipeId).map(mapper::toDomain);
	}

	@Override
	public void delete(@NonNull UUID householdId, @NonNull UUID recipeId) {
		repository.findByHouseholdIdAndId(householdId, recipeId).ifPresent(repository::delete);
	}

	@Override
	public void renameAuthor(@NonNull UUID householdId, @NonNull UUID authorId, @NonNull String authorName) {
		repository.renameAuthor(householdId, authorId, authorName);
	}

	@Override
	public Map<UUID, String> findNames(@NonNull UUID householdId, @NonNull Collection<UUID> recipeIds) {
		// Turns the found rows into a lookup of the name by the ID of the recipe.
		return repository.findNames(householdId, recipeIds).stream()
				.collect(Collectors.toMap(RecipeName::id, RecipeName::name));
	}

	@Override
	public Map<UUID, List<Ingredient>> findIngredients(@NonNull UUID householdId, @NonNull Collection<UUID> recipeIds) {
		// Turns the found recipes into a lookup of their ingredients by the ID of the recipe.
		return repository.findByHouseholdIdAndIdIn(householdId, recipeIds).stream()
				.collect(Collectors.toMap(RecipeEntity::getId, recipe -> mapper.toIngredients(recipe.getIngredients())));
	}

	@Override
	public boolean exists(@NonNull UUID householdId, @NonNull UUID recipeId) {
		return repository.existsByHouseholdIdAndId(householdId, recipeId);
	}

	@Override
	public RecipePage findPage(UUID householdId, int page, int size, RecipeOrder order) {
		var chosen = order.key() + (order.ascending() ? "_ASC" : "_DESC");
		var found = repository.findCards(householdId, chosen,
				PageRequest.of(page, size));
		var cards = found.map(RecipePersistenceAdapter::toSummary).getContent();
		return new RecipePage(withLabels(cards), page, size, found.getTotalElements());
	}

	private static RecipeSummary toSummary(RecipeCardRow card) {
		var rating = new Rating(card.getRatingCount(), Optional.ofNullable(card.getAverage()), Optional.empty());
		return new RecipeSummary(card.getId(), card.getName(), Difficulty.valueOf(card.getDifficulty()),
				card.getPortions(), List.of(), rating);
	}

	/** One query for the labels of all the cards, not one per card. */
	private List<RecipeSummary> withLabels(List<RecipeSummary> cards) {
		// The names of the labels by recipe, in the order the database sorted them.
		var labels = repository.findLabelNames(cards.stream().map(RecipeSummary::id).toList()).stream()
				.collect(Collectors.groupingBy(RecipeLabelName::recipeId,
						Collectors.mapping(RecipeLabelName::name, Collectors.toList())));
		return cards.stream().map(card -> card.withLabels(labels.getOrDefault(card.id(), List.of()))).toList();
	}

}
