package cz.pulec.doma.application.ports.in;

import java.util.List;

public interface ListUnitsUseCase {

	/** The units an ingredient may have, in the order in which they are offered. */
	List<String> listUnits();

}
