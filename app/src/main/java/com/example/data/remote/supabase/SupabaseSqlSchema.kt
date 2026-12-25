package com.example.data.remote.supabase

object SupabaseSqlSchema {

    val SQL_SCRIPT = """
-- ==============================================================================
-- SPIN GHAR MOBILE CENTER (سپین غر موبایل سنټر)
-- SUPABASE POSTGRESQL DATABASE SCHEMA & SECURITY POLICIES
-- URL: https://sgqajgcnhaukkscjtumz.supabase.co
-- ==============================================================================

-- 1. CUSTOMERS TABLE (د پیرودونکو جدول)
CREATE TABLE IF NOT EXISTS public.customers (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    username TEXT,
    phone TEXT,
    address TEXT,
    login_code TEXT UNIQUE NOT NULL,
    created_at BIGINT DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)
);

CREATE INDEX IF NOT EXISTS idx_customers_login_code ON public.customers(login_code);
CREATE INDEX IF NOT EXISTS idx_customers_name ON public.customers(name);

-- 2. APP USERS / STAFF TABLE (د اداري کارکوونکو جدول - مدیر او مرستیال)
CREATE TABLE IF NOT EXISTS public.app_users (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    login_code TEXT UNIQUE NOT NULL,
    role TEXT NOT NULL DEFAULT 'CUSTOMER',
    created_at BIGINT DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)
);

-- Seed initial Admin and Manager credentials
INSERT INTO public.app_users (id, name, login_code, role)
VALUES 
    (1, 'Speen Ghar Mobile Center', 'Mushfiq556528', 'ADMIN'),
    (2, 'SGM', 'SGM556528', 'MANAGER')
ON CONFLICT (login_code) DO UPDATE SET name = EXCLUDED.name, role = EXCLUDED.role;

-- 3. SALE ITEMS TABLE (د پلورل شویو او ثبت شویو اجناسو جدول)
CREATE TABLE IF NOT EXISTS public.sale_items (
    id BIGINT PRIMARY KEY,
    customer_id BIGINT,
    customer_name TEXT,
    item_name TEXT NOT NULL,
    item_price DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    year INT NOT NULL DEFAULT 2026,
    month INT NOT NULL DEFAULT 1,
    day INT NOT NULL DEFAULT 1,
    hour INT NOT NULL DEFAULT 12,
    minute INT NOT NULL DEFAULT 0,
    is_am BOOLEAN NOT NULL DEFAULT true,
    status TEXT NOT NULL DEFAULT 'NONE',
    status_active BOOLEAN NOT NULL DEFAULT false,
    details TEXT,
    created_at BIGINT DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)
);

CREATE INDEX IF NOT EXISTS idx_sale_items_customer_id ON public.sale_items(customer_id);

-- 4. DEBT RECORDS TABLE (د پورونو او قرضدارانو جدول)
CREATE TABLE IF NOT EXISTS public.debt_records (
    id BIGINT PRIMARY KEY,
    customer_id BIGINT,
    customer_name TEXT,
    debt_amount DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    reason_description TEXT,
    date_string TEXT,
    time_string TEXT,
    is_settled BOOLEAN NOT NULL DEFAULT false,
    settlement_reason TEXT,
    timestamp BIGINT DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)
);

CREATE INDEX IF NOT EXISTS idx_debts_customer_name ON public.debt_records(customer_name);

-- 5. CASH PAYMENTS TABLE (د نغدو رسېدونو جدول)
CREATE TABLE IF NOT EXISTS public.cash_payments (
    id BIGINT PRIMARY KEY,
    customer_id BIGINT,
    customer_name TEXT,
    amount DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    note TEXT,
    date_string TEXT,
    timestamp BIGINT DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)
);

-- 6. INVENTORY ITEMS TABLE (د ګودام د اجناسو جدول)
CREATE TABLE IF NOT EXISTS public.inventory_items (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    stock_quantity INT NOT NULL DEFAULT 0,
    min_threshold INT NOT NULL DEFAULT 5,
    sold_count INT NOT NULL DEFAULT 0,
    unit_price DOUBLE PRECISION NOT NULL DEFAULT 0.0
);

-- 7. ROW LEVEL SECURITY (RLS) POLICIES
ALTER TABLE public.customers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.app_users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sale_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.debt_records ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cash_payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.inventory_items ENABLE ROW LEVEL SECURITY;

-- Allow unrestricted API Read & Write access for our app clients
DROP POLICY IF EXISTS "Public Full Access Customers" ON public.customers;
CREATE POLICY "Public Full Access Customers" ON public.customers FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Public Full Access App Users" ON public.app_users;
CREATE POLICY "Public Full Access App Users" ON public.app_users FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Public Full Access Sale Items" ON public.sale_items;
CREATE POLICY "Public Full Access Sale Items" ON public.sale_items FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Public Full Access Debt Records" ON public.debt_records;
CREATE POLICY "Public Full Access Debt Records" ON public.debt_records FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Public Full Access Cash Payments" ON public.cash_payments;
CREATE POLICY "Public Full Access Cash Payments" ON public.cash_payments FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Public Full Access Inventory Items" ON public.inventory_items;
CREATE POLICY "Public Full Access Inventory Items" ON public.inventory_items FOR ALL USING (true) WITH CHECK (true);
""".trimIndent()
}
