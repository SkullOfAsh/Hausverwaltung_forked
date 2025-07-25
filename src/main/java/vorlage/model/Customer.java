package vorlage.model;

import java.time.LocalDate;
import java.util.UUID;

public class Customer {
	
	public static enum Gender {
		D, // divers
		M, // männlich
		U, // unbekannt
		W; // weiblich
	}

	private LocalDate birthDate;
	private String firstName, lastName;
	private Gender gender;
	private UUID id;

	public LocalDate getBirthDate() {
		return birthDate;
	}

	public String getFirstName() {
		return firstName;
	}

	public Gender getGender() {
		return gender;
	}

	public UUID getId() {
		return id;
	}

	public String getLastName() {
		return lastName;
	}

	public void setBirthDate(final LocalDate birthDate) {
		this.birthDate = birthDate;
	}

	public void setFirstName(final String firstName) {
		this.firstName = firstName;
	}

	public void setGender(final Gender gender) {
		this.gender = gender;
	}

	public void setId(final UUID id) {
		this.id = id;
	}

	public void setLastName(final String lastName) {
		this.lastName = lastName;
	}

}