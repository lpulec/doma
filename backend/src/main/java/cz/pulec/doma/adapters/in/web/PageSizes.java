package cz.pulec.doma.adapters.in.web;

import java.util.Set;

/** The generated API does not check the allowed values of the page size. */
final class PageSizes {

	private static final Set<Integer> OFFERED = Set.of(12, 24, 48);

	private PageSizes() {
	}

	static int requireOffered(int size) {
		if (!OFFERED.contains(size)) {
			throw new InvalidPageSizeException(size);
		}
		return size;
	}

}
