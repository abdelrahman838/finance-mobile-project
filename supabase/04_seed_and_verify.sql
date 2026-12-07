-- ============================================================================
-- 04_seed_and_verify.sql: SAMPLE DATA FOR ALEX & SARAH
-- Prerequisite: create alex@example.com & sarah@example.com in Auth -> Users
-- ============================================================================

DO $$
DECLARE
    v_alex_id UUID;
    v_sarah_id UUID;
    v_emergency_goal_id BIGINT;
    v_trip_goal_id BIGINT;
BEGIN
    SELECT id INTO v_alex_id FROM public.profiles WHERE email = 'alex@example.com';
    SELECT id INTO v_sarah_id FROM public.profiles WHERE email = 'sarah@example.com';

    IF v_alex_id IS NULL OR v_sarah_id IS NULL THEN
        RAISE EXCEPTION 'Create alex@example.com and sarah@example.com in Authentication -> Users first!';
    END IF;

    UPDATE public.profiles SET name = 'Alex' WHERE id = v_alex_id;
    UPDATE public.profiles SET name = 'Sarah' WHERE id = v_sarah_id;

    IF NOT EXISTS (SELECT 1 FROM public.transactions WHERE user_id = v_alex_id) THEN
        INSERT INTO public.goals (user_id, title, description, target_amount, current_amount, deadline, icon, color, category)
        VALUES (v_alex_id, 'Emergency Fund', '6 months of living expenses', 2000.00, 500.00, CURRENT_DATE + INTERVAL '180 days', 'shield', '#4CAF50', 'Savings')
        RETURNING goal_id INTO v_emergency_goal_id;

        INSERT INTO public.goals (user_id, title, description, target_amount, current_amount, deadline, icon, color, category)
        VALUES (v_alex_id, 'New Headphones', 'Noise cancelling headphones', 200.00, 0.00, CURRENT_DATE + INTERVAL '45 days', 'headphones', '#2196F3', 'Tech');

        INSERT INTO public.transactions (user_id, goal_id, type, amount, category, title, description, date, time)
        VALUES
            (v_alex_id, NULL, 'INCOME',  3200.00, 'MORE',      'Salary',              'Monthly Salary',                   CURRENT_DATE - 2, '09:00'),
            (v_alex_id, NULL, 'EXPENSE',   84.20, 'FOOD',      'Whole Foods Market',  'Groceries',                        CURRENT_DATE,     '14:40'),
            (v_alex_id, NULL, 'EXPENSE',   18.50, 'TRANSPORT', 'Uber Trip Downtown',  'Transport',                        CURRENT_DATE,     '11:15'),
            (v_alex_id, NULL, 'EXPENSE',   62.00, 'BILLS',     'Electric Bill',       'Utilities',                        CURRENT_DATE - 1, '18:30'),
            (v_alex_id, v_emergency_goal_id, 'EXPENSE', 500.00, 'GOALS', 'Goal Contribution: Emergency Fund', 'Added to goal "Emergency Fund"', CURRENT_DATE - 1, '19:00');
    END IF;

    IF NOT EXISTS (SELECT 1 FROM public.transactions WHERE user_id = v_sarah_id) THEN
        INSERT INTO public.goals (user_id, title, description, target_amount, current_amount, deadline, icon, color, category)
        VALUES (v_sarah_id, 'Summer Trip', 'Flights & hotel', 1200.00, 200.00, CURRENT_DATE + INTERVAL '120 days', 'flight', '#FF9800', 'Travel')
        RETURNING goal_id INTO v_trip_goal_id;

        INSERT INTO public.transactions (user_id, goal_id, type, amount, category, title, description, date, time)
        VALUES
            (v_sarah_id, NULL, 'INCOME',  1500.00, 'MORE',     'Freelance Project',  'Freelance Design',                 CURRENT_DATE - 2, '10:00'),
            (v_sarah_id, NULL, 'EXPENSE',  129.90, 'SHOPPING', 'H&M - Fall Fit',     'Shopping',                         CURRENT_DATE - 3, '16:20'),
            (v_sarah_id, NULL, 'EXPENSE',   24.00, 'FUN',      'Cinema - Dune 2',    'Entertainment',                    CURRENT_DATE - 1, '21:00'),
            (v_sarah_id, NULL, 'EXPENSE',    6.40, 'FOOD',     'Blue Bottle Coffee', 'Food',                             CURRENT_DATE - 4, '08:10'),
            (v_sarah_id, v_trip_goal_id, 'EXPENSE', 200.00, 'GOALS', 'Goal Contribution: Summer Trip', 'Added to goal "Summer Trip"', CURRENT_DATE - 1, '21:30');
    END IF;
END $$;
