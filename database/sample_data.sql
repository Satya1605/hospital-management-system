-- OPTIONAL demo data. Run AFTER the app has started once (so tables exist):
--   mysql -u root -p hospital_pro < database/sample_data.sql
USE hospital_pro;

INSERT INTO doctors (name, specialization, phone, email, fee, available_days) VALUES
 ('Dr. Rutvik Sharma', 'Surgeon',      '9820011111', 'rutvik@medicare.com', 1200.00, 'Mon-Fri'),
 ('Dr. Raj Mehta',     'General Physician', '9820022222', 'raj@medicare.com',  500.00, 'Mon-Sat'),
 ('Dr. Anita Desai',   'Cardiologist', '9820033333', 'anita@medicare.com', 1500.00, 'Tue-Sat'),
 ('Dr. Sameer Khan',   'Pediatrician', '9820044444', 'sameer@medicare.com',  700.00, 'Mon-Sat');

INSERT INTO patients (name, age, gender, phone, blood_group, disease, address) VALUES
 ('Tejas Patil',  21, 'Male',   '9930011111', 'O+',  'Typhoid',            'Andheri, Mumbai'),
 ('Yash Jadhav',  34, 'Male',   '9930022222', 'B+',  'Kidney transplant',  'Thane'),
 ('Priya Nair',   28, 'Female', '9930033333', 'A+',  'Migraine',           'Dadar, Mumbai'),
 ('Aarav Shah',    7, 'Male',   '9930044444', 'AB+', 'Seasonal cold',      'Borivali, Mumbai');

INSERT INTO appointments (patient_id, doctor_id, appt_date, appt_time, status, notes)
SELECT p.id, d.id, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '10:00:00', 'Scheduled', 'First consultation'
FROM patients p, doctors d WHERE p.name='Tejas Patil' AND d.name='Dr. Raj Mehta';
INSERT INTO appointments (patient_id, doctor_id, appt_date, appt_time, status, notes)
SELECT p.id, d.id, CURDATE(), '19:00:00', 'Scheduled', 'Follow-up'
FROM patients p, doctors d WHERE p.name='Yash Jadhav' AND d.name='Dr. Rutvik Sharma';
INSERT INTO appointments (patient_id, doctor_id, appt_date, appt_time, status, notes)
SELECT p.id, d.id, DATE_ADD(CURDATE(), INTERVAL 3 DAY), '11:30:00', 'Scheduled', ''
FROM patients p, doctors d WHERE p.name='Priya Nair' AND d.name='Dr. Anita Desai';

INSERT INTO invoices (patient_id, description, amount, status, paid_at)
SELECT id, 'Consultation - Dr. Raj Mehta', 500.00, 'Paid', NOW() FROM patients WHERE name='Tejas Patil';
INSERT INTO invoices (patient_id, description, amount, status)
SELECT id, 'Lab tests', 2300.00, 'Unpaid' FROM patients WHERE name='Yash Jadhav';
