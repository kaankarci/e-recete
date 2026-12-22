ALTER TABLE prescription ADD CONSTRAINT IF NOT EXISTS uk_prescription_business_key
    UNIQUE (hospital_code, external_prescription_id);
