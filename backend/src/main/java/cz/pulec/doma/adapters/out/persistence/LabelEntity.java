package cz.pulec.doma.adapters.out.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "label")
@Getter
@Setter
public class LabelEntity {

	@Id
	private UUID id;

	private UUID householdId;

	private String name;

	private String nameKey;

}
