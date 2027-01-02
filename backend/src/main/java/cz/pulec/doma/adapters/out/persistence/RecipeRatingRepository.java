package cz.pulec.doma.adapters.out.persistence;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Ratings are only counted and averaged, so they have no entity of their own. */
interface RecipeRatingRepository extends Repository<RecipeEntity, UUID> {

	// One statement, so that a double click cannot create two ratings or fail.
	@Modifying
	@Query(nativeQuery = true, value = """
			insert into recipe_rating (recipe_id, user_id, stars)
			values (:recipeId, :userId, :stars)
			on conflict (recipe_id, user_id) do update set stars = excluded.stars
			""")
	void save(UUID recipeId, UUID userId, int stars);

	@Query(nativeQuery = true, value = """
			select count(*) as count, avg(stars) as average, max(stars) filter (where user_id = :userId) as own
			from recipe_rating
			where recipe_id = :recipeId
			""")
	Totals findTotals(UUID recipeId, UUID userId);

	interface Totals {

		int getCount();

		BigDecimal getAverage();

		Integer getOwn();

	}

}
