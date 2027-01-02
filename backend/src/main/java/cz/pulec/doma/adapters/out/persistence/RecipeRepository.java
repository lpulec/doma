package cz.pulec.doma.adapters.out.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface RecipeRepository extends JpaRepository<RecipeEntity, UUID> {

	Optional<RecipeEntity> findByHouseholdIdAndId(UUID householdId, UUID id);

	// A bulk update leaves the version alone, so that a rename does not collide with an edit of the recipe.
	@Modifying
	@Query("""
			update RecipeEntity recipe set recipe.authorName = :authorName
			where recipe.householdId = :householdId and recipe.authorId = :authorId
			""")
	void renameAuthor(UUID householdId, UUID authorId, String authorName);

	boolean existsByHouseholdIdAndId(UUID householdId, UUID id);

	// Native, because ratings have no entity. The average is computed here, so that the list can be sorted by it.
	@Query(nativeQuery = true, value = """
			select recipe.id as id, recipe.name as name, recipe.difficulty as difficulty, recipe.portions as portions,
					count(rating.stars) as "ratingCount", avg(rating.stars) as average
			from recipe
			left join recipe_rating rating on rating.recipe_id = recipe.id
			where recipe.household_id = :householdId
			group by recipe.id
			order by
					case when :chosen = 'NAME_ASC' then recipe.name end collate "cs-x-icu" asc,
					case when :chosen = 'NAME_DESC' then recipe.name end collate "cs-x-icu" desc,
					case when :chosen = 'CREATED_ASC' then recipe.created_at end asc,
					case when :chosen = 'RATING_DESC' then avg(rating.stars) end desc nulls last,
					case when :chosen = 'RATING_ASC' then avg(rating.stars) end asc nulls last,
					recipe.created_at desc, recipe.id
			""", countQuery = "select count(*) from recipe where household_id = :householdId")
	Page<RecipeCardRow> findCards(UUID householdId, String chosen, Pageable pageable);

	@EntityGraph(attributePaths = "ingredients")
	List<RecipeEntity> findByHouseholdIdAndIdIn(UUID householdId, Collection<UUID> recipeIds);

	@Query("""
			select new cz.pulec.doma.adapters.out.persistence.RecipeName(recipe.id, recipe.name)
			from RecipeEntity recipe
			where recipe.householdId = :householdId and recipe.id in :recipeIds
			""")
	List<RecipeName> findNames(UUID householdId, Collection<UUID> recipeIds);

	@Query("""
			select new cz.pulec.doma.adapters.out.persistence.RecipeLabelName(recipe.id, label.name)
			from RecipeEntity recipe join recipe.labels label
			where recipe.id in :recipeIds
			order by label.name
			""")
	List<RecipeLabelName> findLabelNames(List<UUID> recipeIds);

}
