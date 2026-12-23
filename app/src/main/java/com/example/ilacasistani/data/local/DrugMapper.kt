package com.example.ilacasistani.data.local

import com.example.ilacasistani.domain.model.Drug

// Room satırını ekranın kullandığı ilaç modeline çevirir.
fun DrugEntity.toDrug() = Drug(
    name = name,
    barcode = barcode,
    activeIngredient = activeIngredient,
    producer = producer,
    price = price,
    prescription = prescription,
    reimbursement = reimbursement,
    form = form,
    atcCode = atcCode,
    purpose = purpose,
    usage = usage,
    avoid = avoid,
    warnings = warnings,
    sideEffects = sideEffects,
    equivalents = equivalents,
    otherForms = otherForms,
    sourceUrl = sourceUrl,
    savedAt = savedAt
)

// Ekrandaki ilacı tablo satırına çevirir.
fun Drug.toEntity() = DrugEntity(
    sourceUrl = sourceUrl,
    name = name,
    barcode = barcode,
    activeIngredient = activeIngredient,
    producer = producer,
    price = price,
    prescription = prescription,
    reimbursement = reimbursement,
    form = form,
    atcCode = atcCode,
    purpose = purpose,
    usage = usage,
    avoid = avoid,
    warnings = warnings,
    sideEffects = sideEffects,
    equivalents = equivalents,
    otherForms = otherForms,
    savedAt = savedAt
)
