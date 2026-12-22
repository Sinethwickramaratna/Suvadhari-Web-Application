-- =============================================================================
-- Reference data. Rows written here have created_by = NULL (the system).
-- Hospitals are not seeded here: HospitalSeeder loads seed/hospitals.json.
-- =============================================================================

-- Sri Lanka: 9 provinces and 25 districts (Department of Census and Statistics codes)
INSERT INTO provinces (province_id, province_name) VALUES
    (1, 'Western Province'),
    (2, 'Central Province'),
    (3, 'Southern Province'),
    (4, 'Northern Province'),
    (5, 'Eastern Province'),
    (6, 'North Western Province'),
    (7, 'North Central Province'),
    (8, 'Uva Province'),
    (9, 'Sabaragamuwa Province');

INSERT INTO districts (district_id, district_name, province_id) VALUES
    (11, 'Colombo', 1),
    (12, 'Gampaha', 1),
    (13, 'Kalutara', 1),
    (21, 'Kandy', 2),
    (22, 'Matale', 2),
    (23, 'Nuwara Eliya', 2),
    (31, 'Galle', 3),
    (32, 'Matara', 3),
    (33, 'Hambantota', 3),
    (41, 'Jaffna', 4),
    (42, 'Mannar', 4),
    (43, 'Vavuniya', 4),
    (44, 'Mullaitivu', 4),
    (45, 'Kilinochchi', 4),
    (51, 'Batticaloa', 5),
    (52, 'Ampara', 5),
    (53, 'Trincomalee', 5),
    (61, 'Kurunegala', 6),
    (62, 'Puttalam', 6),
    (71, 'Anuradhapura', 7),
    (72, 'Polonnaruwa', 7),
    (81, 'Badulla', 8),
    (82, 'Monaragala', 8),
    (91, 'Ratnapura', 9),
    (92, 'Kegalle', 9);

INSERT INTO roles (role_name) VALUES ('PATIENT'), ('DOCTOR'), ('ADMIN'), ('PHARMACY');

INSERT INTO specialities (speciality_name) VALUES
    ('Anaesthesiology'),
    ('Cardiology'),
    ('Cardiothoracic Surgery'),
    ('Community Medicine'),
    ('Dermatology'),
    ('Emergency Medicine'),
    ('Endocrinology'),
    ('ENT (Otorhinolaryngology)'),
    ('Family Medicine / General Practice'),
    ('Gastroenterology'),
    ('General Medicine'),
    ('General Surgery'),
    ('Haematology'),
    ('Nephrology'),
    ('Neurology'),
    ('Neurosurgery'),
    ('Obstetrics and Gynaecology'),
    ('Oncology'),
    ('Ophthalmology'),
    ('Orthopaedic Surgery'),
    ('Paediatrics'),
    ('Pathology'),
    ('Psychiatry'),
    ('Radiology'),
    ('Respiratory Medicine'),
    ('Rheumatology'),
    ('Urology'),
    ('Venereology'),
    ('Other');

INSERT INTO departments (department_name) VALUES
    ('Accident and Emergency'),
    ('Anaesthesia'),
    ('Cardiology'),
    ('Dermatology'),
    ('ENT'),
    ('General Medicine'),
    ('General Surgery'),
    ('Intensive Care Unit'),
    ('Laboratory'),
    ('Neurology'),
    ('Obstetrics and Gynaecology'),
    ('Oncology'),
    ('Ophthalmology'),
    ('Orthopaedics'),
    ('Outpatient Department (OPD)'),
    ('Paediatrics'),
    ('Psychiatry'),
    ('Radiology'),
    ('Renal'),
    ('Other');

INSERT INTO hospital_roles (role_name) VALUES
    ('Hospital Director'),
    ('Hospital Administrator'),
    ('Medical Records Officer'),
    ('Nursing Officer'),
    ('Ward Manager'),
    ('Laboratory Officer'),
    ('IT Officer'),
    ('Front Desk Officer'),
    ('Other');

INSERT INTO allergy_types (type_name) VALUES
    ('Drug / Medication'),
    ('Food'),
    ('Environmental (pollen, dust, mould)'),
    ('Insect sting or bite'),
    ('Animal'),
    ('Latex'),
    ('Contact (skin)'),
    ('Other');

INSERT INTO medical_condition_types (type_name) VALUES
    ('Cardiovascular (heart and blood vessels)'),
    ('Respiratory (lungs and breathing)'),
    ('Endocrine and metabolic (e.g. diabetes, thyroid)'),
    ('Neurological'),
    ('Mental health'),
    ('Digestive'),
    ('Kidney and urinary'),
    ('Musculoskeletal'),
    ('Skin'),
    ('Blood disorder'),
    ('Cancer'),
    ('Infectious disease'),
    ('Genetic or congenital'),
    ('Other');
