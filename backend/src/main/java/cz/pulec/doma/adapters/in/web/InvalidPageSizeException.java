package cz.pulec.doma.adapters.in.web;

/** The asked number of items per page is not one of those offered. */
class InvalidPageSizeException extends RuntimeException {

	InvalidPageSizeException(int size) {
		super("%d is not an offered page size.".formatted(size));
	}

}
