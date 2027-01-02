package cz.pulec.doma.adapters.in.web.mapper;

import cz.pulec.doma.adapters.in.web.api.model.MealPlan;
import cz.pulec.doma.adapters.in.web.api.model.MealPlans;
import cz.pulec.doma.domain.model.MealPlanView;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MealPlanWebMapper {

	@Mapping(target = ".", source = "plan")
	MealPlan toResponse(MealPlanView view);

	default MealPlans toResponse(List<MealPlanView> views) {
		// Converts every plan the same way as a single one.
		return new MealPlans().items(views.stream().map(this::toResponse).toList());
	}

	default OffsetDateTime toOffsetDateTime(Instant instant) {
		return instant.atOffset(ZoneOffset.UTC);
	}

}
