-- ============================================================================
-- 03_rpc_functions.sql: ATOMIC POSTGRESQL RPC FUNCTIONS (KOTLIN & FLUTTER)
-- ============================================================================

CREATE OR REPLACE FUNCTION public.get_user_balance()
RETURNS DOUBLE PRECISION
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = public
AS $$
DECLARE
    v_user_id UUID := auth.uid();
    v_balance DOUBLE PRECISION;
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'NOT_AUTHENTICATED' USING ERRCODE = 'P0001';
    END IF;

    SELECT COALESCE(
        SUM(CASE WHEN type = 'INCOME' THEN amount ELSE -amount END),
        0.0
    )
    INTO v_balance
    FROM public.transactions
    WHERE user_id = v_user_id;

    RETURN v_balance;
END;
$$;

CREATE OR REPLACE FUNCTION public.contribute_to_goal(
    p_goal_id BIGINT,
    p_amount DOUBLE PRECISION,
    p_date DATE DEFAULT CURRENT_DATE,
    p_time TEXT DEFAULT NULL
)
RETURNS public.goals
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = public
AS $$
DECLARE
    v_user_id UUID := auth.uid();
    v_goal public.goals;
    v_balance DOUBLE PRECISION;
    v_tx_date DATE := COALESCE(p_date, CURRENT_DATE);
    v_tx_time TEXT := COALESCE(NULLIF(TRIM(p_time), ''), to_char(now(), 'HH24:MI'));
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'NOT_AUTHENTICATED' USING ERRCODE = 'P0001';
    END IF;

    IF p_amount IS NULL OR p_amount <= 0 THEN
        RAISE EXCEPTION 'INVALID_AMOUNT: Contribution amount must be greater than 0'
            USING ERRCODE = 'P0001';
    END IF;

    PERFORM 1 FROM public.profiles WHERE id = v_user_id FOR UPDATE;

    SELECT *
    INTO v_goal
    FROM public.goals
    WHERE goal_id = p_goal_id AND user_id = v_user_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'GOAL_NOT_FOUND' USING ERRCODE = 'P0001';
    END IF;

    v_balance := public.get_user_balance();
    IF v_balance < p_amount THEN
        RAISE EXCEPTION 'INSUFFICIENT_BALANCE: Available balance (%) is less than contribution amount (%)',
            round(v_balance::numeric, 2), round(p_amount::numeric, 2)
            USING ERRCODE = 'P0001';
    END IF;

    UPDATE public.goals
    SET current_amount = current_amount + p_amount
    WHERE goal_id = p_goal_id AND user_id = v_user_id
    RETURNING * INTO v_goal;

    INSERT INTO public.transactions (
        user_id, goal_id, type, amount, category, title, description, date, time
    )
    VALUES (
        v_user_id,
        p_goal_id,
        'EXPENSE',
        p_amount,
        'GOALS',
        'Goal Contribution: ' || v_goal.title,
        'Added to goal "' || v_goal.title || '"',
        v_tx_date,
        v_tx_time
    );

    RETURN v_goal;
END;
$$;

CREATE OR REPLACE FUNCTION public.withdraw_from_goal(
    p_goal_id BIGINT,
    p_amount DOUBLE PRECISION,
    p_date DATE DEFAULT CURRENT_DATE,
    p_time TEXT DEFAULT NULL
)
RETURNS public.goals
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = public
AS $$
DECLARE
    v_user_id UUID := auth.uid();
    v_goal public.goals;
    v_tx_date DATE := COALESCE(p_date, CURRENT_DATE);
    v_tx_time TEXT := COALESCE(NULLIF(TRIM(p_time), ''), to_char(now(), 'HH24:MI'));
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'NOT_AUTHENTICATED' USING ERRCODE = 'P0001';
    END IF;

    IF p_amount IS NULL OR p_amount <= 0 THEN
        RAISE EXCEPTION 'INVALID_AMOUNT: Withdrawal amount must be greater than 0'
            USING ERRCODE = 'P0001';
    END IF;

    PERFORM 1 FROM public.profiles WHERE id = v_user_id FOR UPDATE;

    SELECT *
    INTO v_goal
    FROM public.goals
    WHERE goal_id = p_goal_id AND user_id = v_user_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'GOAL_NOT_FOUND' USING ERRCODE = 'P0001';
    END IF;

    IF v_goal.current_amount < p_amount THEN
        RAISE EXCEPTION 'INSUFFICIENT_GOAL_FUNDS: Goal only has % saved',
            round(v_goal.current_amount::numeric, 2)
            USING ERRCODE = 'P0001';
    END IF;

    UPDATE public.goals
    SET current_amount = current_amount - p_amount
    WHERE goal_id = p_goal_id AND user_id = v_user_id
    RETURNING * INTO v_goal;

    INSERT INTO public.transactions (
        user_id, goal_id, type, amount, category, title, description, date, time
    )
    VALUES (
        v_user_id,
        p_goal_id,
        'INCOME',
        p_amount,
        'GOALS',
        'Goal Withdrawal: ' || v_goal.title,
        'Withdrawn from goal "' || v_goal.title || '"',
        v_tx_date,
        v_tx_time
    );

    RETURN v_goal;
END;
$$;

CREATE OR REPLACE FUNCTION public.delete_goal_with_refund(
    p_goal_id BIGINT,
    p_date DATE DEFAULT CURRENT_DATE,
    p_time TEXT DEFAULT NULL
)
RETURNS DOUBLE PRECISION
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = public
AS $$
DECLARE
    v_user_id UUID := auth.uid();
    v_goal public.goals;
    v_refund DOUBLE PRECISION;
    v_tx_date DATE := COALESCE(p_date, CURRENT_DATE);
    v_tx_time TEXT := COALESCE(NULLIF(TRIM(p_time), ''), to_char(now(), 'HH24:MI'));
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'NOT_AUTHENTICATED' USING ERRCODE = 'P0001';
    END IF;

    PERFORM 1 FROM public.profiles WHERE id = v_user_id FOR UPDATE;

    SELECT *
    INTO v_goal
    FROM public.goals
    WHERE goal_id = p_goal_id AND user_id = v_user_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'GOAL_NOT_FOUND' USING ERRCODE = 'P0001';
    END IF;

    v_refund := v_goal.current_amount;

    IF v_refund > 0 THEN
        INSERT INTO public.transactions (
            user_id, goal_id, type, amount, category, title, description, date, time
        )
        VALUES (
            v_user_id,
            NULL,
            'INCOME',
            v_refund,
            'GOALS',
            'Goal Refund: ' || v_goal.title,
            'Refund from deleted goal "' || v_goal.title || '"',
            v_tx_date,
            v_tx_time
        );
    END IF;

    DELETE FROM public.goals
    WHERE goal_id = p_goal_id AND user_id = v_user_id;

    RETURN v_refund;
END;
$$;

REVOKE ALL ON FUNCTION public.get_user_balance() FROM PUBLIC;
REVOKE ALL ON FUNCTION public.contribute_to_goal(BIGINT, DOUBLE PRECISION, DATE, TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION public.withdraw_from_goal(BIGINT, DOUBLE PRECISION, DATE, TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION public.delete_goal_with_refund(BIGINT, DATE, TEXT) FROM PUBLIC;

GRANT EXECUTE ON FUNCTION public.get_user_balance() TO authenticated;
GRANT EXECUTE ON FUNCTION public.contribute_to_goal(BIGINT, DOUBLE PRECISION, DATE, TEXT) TO authenticated;
GRANT EXECUTE ON FUNCTION public.withdraw_from_goal(BIGINT, DOUBLE PRECISION, DATE, TEXT) TO authenticated;
GRANT EXECUTE ON FUNCTION public.delete_goal_with_refund(BIGINT, DATE, TEXT) TO authenticated;
