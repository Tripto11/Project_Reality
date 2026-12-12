package com.projectreality.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A financial snapshot. Updates are always NEW records - history is never
 * overwritten, so budget changes stay auditable.
 */
@Entity
@Table(name = "financial_records")
public class FinancialRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Project project;

    private LocalDate recordDate = LocalDate.now();
    private BigDecimal released = BigDecimal.ZERO;
    private BigDecimal expenditure = BigDecimal.ZERO;
    private BigDecimal contractorPayment = BigDecimal.ZERO;
    private String note;
    private String source;

    public FinancialRecord() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public LocalDate getRecordDate() { return recordDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }
    public BigDecimal getReleased() { return released; }
    public void setReleased(BigDecimal released) { this.released = released; }
    public BigDecimal getExpenditure() { return expenditure; }
    public void setExpenditure(BigDecimal expenditure) { this.expenditure = expenditure; }
    public BigDecimal getContractorPayment() { return contractorPayment; }
    public void setContractorPayment(BigDecimal contractorPayment) { this.contractorPayment = contractorPayment; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public BigDecimal remaining() {
        return released.subtract(expenditure);
    }
}
