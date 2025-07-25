package vorlage.model;

import java.time.LocalDate;
import java.util.UUID;

//@JsonTypeInfo(include = JsonTypeInfo.As.WRAPPER_OBJECT, use = JsonTypeInfo.Id.NAME)
//@JsonTypeName(value = "reading")
public class Reading {

    private Customer customer;
//    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    private LocalDate dateOfReading;
    private UUID id;
    private KindOfMeter kindOfMeter;
    private Double meterCount;
    private String meterId, comment;
    private Boolean substitute;
    
    public static enum KindOfMeter {
        HEIZUNG, STROM, UNBEKANNT, WASSER;
     }

    public String getComment() {
	return comment;
    }

    
    public Customer getCustomer() {
	return customer;
    }

    
    public LocalDate getDateOfReading() {
	return dateOfReading;
    }

    
    public UUID getId() {
	return id;
    }

    
    public KindOfMeter getKindOfMeter() {
	return kindOfMeter;
    }

    
    public Double getMeterCount() {
	return meterCount;
    }

    
    public String getMeterId() {
	return meterId;
    }

    
    public Boolean getSubstitute() {
	return substitute;
    }

    public String printDateOfReading() {
	return dateOfReading == null ? null : dateOfReading.toString();
    }

    
    public void setComment(final String comment) {
	this.comment = comment;
    }

    
    public void setCustomer(final Customer customer) {
	this.customer = customer;
    }

    
    public void setDateOfReading(final LocalDate dateOfReading) {
	this.dateOfReading = dateOfReading;
    }

    
    public void setId(final UUID id) {
	this.id = id;
    }

    
    public void setKindOfMeter(final KindOfMeter kindOfMeter) {
	this.kindOfMeter = kindOfMeter;
    }

    
    public void setMeterCount(final Double meterCount) {
	this.meterCount = meterCount;
    }

    
    public void setMeterId(final String meterId) {
	this.meterId = meterId;
    }

    
    public void setSubstitute(final Boolean substitute) {
	this.substitute = substitute;
    }

}
