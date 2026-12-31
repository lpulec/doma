package cz.pulec.doma.domain.model;

public enum MemberAccess {
	/** A child without an e-mail, there is nobody to invite. */
	NONE,
	INVITED,
	ACCEPTED,
	DECLINED
}
