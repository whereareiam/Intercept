package me.whereareiam.intercept.persistence.database.type;

/**
 * How the connection to a database server is encrypted.
 */
public enum DatabaseEncryption {
	/**
	 * Not encrypted. A server that accepts only encrypted connections refuses it.
	 */
	NONE,
	/**
	 * Encrypted, with any certificate the server shows. Others cannot read along, but nothing proves that the server is
	 * the right one.
	 */
	UNVERIFIED,
	/**
	 * Encrypted, with a certificate that Java trusts and that names the configured host.
	 */
	VERIFIED
}
