-- Demo rows loaded at start-up (H2, in memory).
INSERT INTO products (sku, name, description, category, price, stock_quantity, status, version) VALUES
('ELE-1001', 'Wireless Mouse', 'Ergonomic 2.4 GHz mouse with USB receiver', 'ELECTRONICS', 24.99, 150, 'ACTIVE', 0),
('ELE-1002', 'USB-C Hub', '7-in-1 hub with HDMI and card reader', 'ELECTRONICS', 49.90, 0, 'OUT_OF_STOCK', 0),
('BOO-2001', 'Clean Code', 'A handbook of agile software craftsmanship', 'BOOKS', 37.50, 40, 'ACTIVE', 0),
('HOM-3001', 'Desk Lamp', 'LED lamp with three colour temperatures', 'HOME', 29.00, 75, 'ACTIVE', 0),
('SPO-4001', 'Yoga Mat', NULL, 'SPORTS', 19.99, 200, 'ACTIVE', 0),
('TOY-5001', 'Puzzle 1000', '1000-piece landscape puzzle', 'TOYS', 14.50, 12, 'DISCONTINUED', 0);
