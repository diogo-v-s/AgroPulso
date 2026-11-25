-- Culturas de referencia com parametros agronomicos iniciais
INSERT INTO crops (id, name, base_temp_c, max_stress_temp_c, min_stress_temp_c,
                   reference_rain14d, reference_rain30d, cycle_days)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'Soja',  10.0, 35.0, 5.0, 70.0, 150.0, 120),
    ('22222222-2222-2222-2222-222222222222', 'Milho', 10.0, 35.0, 8.0, 60.0, 130.0, 130),
    ('33333333-3333-3333-3333-333333333333', 'Cafe',  12.0, 32.0, 8.0, 80.0, 180.0, 365),
    ('44444444-4444-4444-4444-444444444444', 'Trigo',  5.0, 30.0, 0.0, 50.0, 110.0, 110)
ON CONFLICT (name) DO NOTHING;
