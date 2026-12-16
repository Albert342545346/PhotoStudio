-- Тестовые данные: 6 клиентов, 5 фотографов, 3 зала, 13 бронирований, платежи, 5 учётных записей (КР 4).
-- Цена бронирования рассчитана по правилам приложения (часы × (ставка + зал) × коэффициент, +20% в выходные, −10% для VIP).

INSERT INTO clients (id, full_name, phone, email, vip, registered_at) VALUES
    (1, 'Иванов Алексей Петрович', '+79161234501', 'ivanov@mail.ru', FALSE, '2026-08-15 10:20:00'),
    (2, 'Смирнова Мария Сергеевна', '+79161234502', 'smirnova@gmail.com', TRUE, '2026-08-20 12:05:00'),
    (3, 'Кузнецов Дмитрий Андреевич', '+79161234503', 'kuznetsov@yandex.ru', FALSE, '2026-09-01 09:40:00'),
    (4, 'Попова Анна Викторовна', '+79161234504', 'popova@mail.ru', TRUE, '2026-09-03 15:30:00'),
    (5, 'Соколов Игорь Николаевич', '+79161234505', 'sokolov@gmail.com', FALSE, '2026-09-10 11:15:00'),
    (6, 'Лебедева Екатерина Олеговна', '+79161234506', 'lebedeva@yandex.ru', FALSE, '2026-09-18 17:50:00');

INSERT INTO photographers (id, full_name, phone, email, specialization, hourly_rate, active) VALUES
    (1, 'Орлов Сергей Михайлович', '+79031110001', 'orlov@photostudio.ru', 'WEDDING', 2500.00, TRUE),
    (2, 'Волкова Ольга Игоревна', '+79031110002', 'volkova@photostudio.ru', 'PORTRAIT', 2000.00, TRUE),
    (3, 'Новиков Артём Павлович', '+79031110003', 'novikov@photostudio.ru', 'PRODUCT', 1800.00, TRUE),
    (4, 'Морозова Дарья Андреевна', '+79031110004', 'morozova@photostudio.ru', 'FAMILY', 2200.00, TRUE),
    (5, 'Белов Кирилл Романович', '+79031110005', 'belov@photostudio.ru', 'LOVE_STORY', 1900.00, FALSE);

INSERT INTO halls (id, name, capacity, hourly_price, description) VALUES
    (1, 'Белый зал', 10, 1200.00, 'Светлая циклорама, естественный свет'),
    (2, 'Лофт', 25, 2000.00, 'Просторный зал с кирпичными стенами'),
    (3, 'Тёмная студия', 6, 1500.00, 'Чёрный фон, студийный свет');

INSERT INTO bookings (id, client_id, photographer_id, hall_id, session_type, status, start_time, end_time, participants, total_price, comment, created_at) VALUES
    (1, 1, 2, 1, 'PORTRAIT', 'COMPLETED', '2026-09-05 11:00:00', '2026-09-05 13:00:00', 1, 7680.00, 'Портрет для резюме', '2026-08-22 10:00:00'),
    (2, 2, 1, 2, 'WEDDING', 'COMPLETED', '2026-09-12 10:00:00', '2026-09-12 16:00:00', 20, 43740.00, 'Свадебная съёмка, 20 гостей', '2026-08-29 10:00:00'),
    (3, 3, 3, 3, 'PRODUCT', 'COMPLETED', '2026-09-17 12:00:00', '2026-09-17 15:00:00', 2, 11880.00, 'Каталог аксессуаров', '2026-09-03 10:00:00'),
    (4, 4, 4, 1, 'FAMILY', 'COMPLETED', '2026-09-26 14:00:00', '2026-09-26 16:00:00', 5, 8078.40, 'Семейная фотосессия', '2026-09-12 10:00:00'),
    (5, 5, 2, 3, 'PORTRAIT', 'COMPLETED', '2026-10-08 15:00:00', '2026-10-08 16:30:00', 1, 5250.00, NULL, '2026-09-24 10:00:00'),
    (6, 6, 5, 1, 'LOVE_STORY', 'CANCELLED', '2026-10-10 17:00:00', '2026-10-10 19:00:00', 2, 8184.00, 'Клиент отменил съёмку', '2026-09-26 10:00:00'),
    (7, 1, 3, 2, 'CORPORATE', 'COMPLETED', '2026-10-15 10:00:00', '2026-10-15 14:00:00', 15, 19760.00, 'Корпоративные портреты сотрудников', '2026-10-01 10:00:00'),
    (8, 5, 4, 3, 'FAMILY', 'CONFIRMED', '2026-10-22 13:00:00', '2026-10-22 15:00:00', 4, 8140.00, 'Съёмка уже прошла — можно завершить', '2026-10-05 10:00:00'),
    (9, 2, 2, 1, 'PORTRAIT', 'CONFIRMED', '2026-11-03 12:00:00', '2026-11-03 14:00:00', 2, 5760.00, NULL, '2026-10-12 10:00:00'),
    (10, 3, 4, 2, 'FAMILY', 'CONFIRMED', '2026-11-07 11:00:00', '2026-11-07 13:00:00', 8, 11088.00, 'Семейный праздник', '2026-10-13 10:00:00'),
    (11, 4, 1, 2, 'WEDDING', 'CREATED', '2026-11-14 12:00:00', '2026-11-14 18:00:00', 22, 43740.00, 'Свадьба, ожидается подтверждение', '2026-10-14 10:00:00'),
    (12, 5, 3, 3, 'PRODUCT', 'CREATED', '2026-11-18 09:30:00', '2026-11-18 12:30:00', 3, 11880.00, 'Съёмка товаров для интернет-магазина', '2026-10-16 10:00:00'),
    (13, 6, 2, 1, 'LOVE_STORY', 'CREATED', '2026-11-21 16:00:00', '2026-11-21 18:00:00', 2, 8448.00, NULL, '2026-10-17 10:00:00');

INSERT INTO payments (booking_id, amount, method, paid_at) VALUES
    (1, 7680.00, 'CARD', '2026-09-04 18:00:00'),
    (2, 21870.00, 'CASH', '2026-09-01 12:00:00'),
    (2, 21870.00, 'TRANSFER', '2026-09-12 17:00:00'),
    (3, 11880.00, 'CARD', '2026-09-17 15:10:00'),
    (4, 8078.40, 'CARD', '2026-09-26 16:05:00'),
    (5, 5250.00, 'CASH', '2026-10-08 16:40:00'),
    (7, 19760.00, 'TRANSFER', '2026-10-14 10:00:00'),
    (9, 2880.00, 'CARD', '2026-10-20 14:00:00'),
    (10, 3326.40, 'CARD', '2026-10-21 09:30:00');

-- Выравниваем последовательности после вставки с явными ID.
SELECT setval(pg_get_serial_sequence('clients', 'id'), (SELECT MAX(id) FROM clients));
SELECT setval(pg_get_serial_sequence('photographers', 'id'), (SELECT MAX(id) FROM photographers));
SELECT setval(pg_get_serial_sequence('halls', 'id'), (SELECT MAX(id) FROM halls));
SELECT setval(pg_get_serial_sequence('bookings', 'id'), (SELECT MAX(id) FROM bookings));

-- КР 4: учётные записи. Пароли: admin — Admin123!, orlov и volkova (фотографы 1 и 2) — Photo123!,
-- ivanov и smirnova (клиенты 1 и 2) — Client123!
    INSERT INTO users (username, password, role) VALUES
        ('admin', '$2a$10$36qOTNf/ONrQjQVBqt0Dy.awpGDrWG2toEiLN1KinKM3iCZ47CrGW', 'ADMIN');
    INSERT INTO users (username, password, role, photographer_id)
        SELECT 'orlov', '$2a$10$4kLNKis4xx/5kKll5uNGu.72BcxdfuRIKcOv6nAuWdnUdAC5NnKGy', 'PHOTOGRAPHER', id FROM photographers WHERE id = 1;
    INSERT INTO users (username, password, role, photographer_id)
        SELECT 'volkova', '$2a$10$4kLNKis4xx/5kKll5uNGu.72BcxdfuRIKcOv6nAuWdnUdAC5NnKGy', 'PHOTOGRAPHER', id FROM photographers WHERE id = 2;
    INSERT INTO users (username, password, role, client_id)
        SELECT 'ivanov', '$2a$10$QS1XFQHs/iX0OvTOASBLWONCBClGTZWNzznd1JmqhRLjxvq7xKfGm', 'USER', id FROM clients WHERE id = 1;
    INSERT INTO users (username, password, role, client_id)
        SELECT 'smirnova', '$2a$10$QS1XFQHs/iX0OvTOASBLWONCBClGTZWNzznd1JmqhRLjxvq7xKfGm', 'USER', id FROM clients WHERE id = 2;
