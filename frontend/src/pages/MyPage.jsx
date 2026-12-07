import {useRef, useState} from "react";
import {Navigate} from "react-router-dom";
import Header from "../components/Header.jsx";
import Footer from "../components/Footer.jsx";
import {changePassword, withdrawAccount} from "../features/auth/api/authApi.js";
import {useAuth} from "../features/auth/hooks/useAuth.js";
import {validatePassword} from "../utils/validation/users.js";
import "../styles/MyPage.css";

const passwordFields = [
  {
    name: "currentPassword",
    label: "현재 비밀번호",
    autoComplete: "current-password",
    hint: "지금 사용 중인 비밀번호를 입력해 주세요.",
  },
  {
    name: "newPassword",
    label: "새 비밀번호",
    autoComplete: "new-password",
    hint: "공백 없이 8~15자로, 영문·숫자·특수문자를 하나 이상씩 넣어 주세요.",
  },
  {
    name: "confirmPassword",
    label: "새 비밀번호 확인",
    autoComplete: "new-password",
    hint: "위에 입력한 새 비밀번호를 한 번 더 입력해 주세요.",
  },
];

function PasswordChangeForm({token, onReauthenticate}) {
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  function handleChange(e) {
    const {name} = e.target;
    setErrors((previous) => ({
      ...previous,
      [name]: undefined,
      ...(name === "newPassword" && {confirmPassword: undefined}),
    }));
    setFormError("");
  }

  async function handleSubmit(e) {
    e.preventDefault();
    if (submitting || !token) return;

    const values = new FormData(e.currentTarget);
    const currentPassword = String(values.get("currentPassword") ?? "");
    const newPassword = String(values.get("newPassword") ?? "");
    const confirmPassword = String(values.get("confirmPassword") ?? "");
    const fieldErrors = {};
    if (!currentPassword) fieldErrors.currentPassword = "현재 비밀번호를 입력해 주세요.";

    for (const [name, value] of Object.entries({newPassword, confirmPassword})) {
      const message = validatePassword(value);
      if (message) fieldErrors[name] = message;
    }

    if (!fieldErrors.newPassword && !fieldErrors.confirmPassword &&
        newPassword !== confirmPassword) {
      fieldErrors.confirmPassword = "새 비밀번호가 일치하지 않습니다.";
    }

    setErrors(fieldErrors);
    setFormError("");
    if (Object.keys(fieldErrors).length > 0) return;

    setSubmitting(true);
    try {
      await changePassword(token, currentPassword, newPassword);
      onReauthenticate(token, "비밀번호가 변경됐습니다. 다시 로그인해 주세요.");
    } catch (error) {
      const response = error instanceof Error ? error.cause : undefined;
      if (response?.status === 401) {
        onReauthenticate(token, "다시 로그인해 주세요.");
        return;
      }

      const serverErrors = response?.status === 400 ? response.errors : undefined;
      if (serverErrors?.currentPassword || serverErrors?.newPassword) {
        setErrors({currentPassword: serverErrors.currentPassword, newPassword: serverErrors.newPassword});
      } else {
        setFormError("비밀번호 변경을 완료하지 못했어요. 다시 시도해 주세요.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form className="my-page-password-fields" onChange={handleChange} onSubmit={handleSubmit}>
      {passwordFields.map(({name, label, autoComplete, hint}) => {
        const id = `my-page-${name}`;
        const error = errors[name];

        return (
          <div className="my-page-password-field" key={name}>
            <label htmlFor={id}>{label}</label>
            <input
              id={id}
              name={name}
              type="password"
              autoComplete={autoComplete}
              disabled={submitting}
              aria-invalid={Boolean(error)}
              aria-describedby={error ? `${id}-error ${id}-hint` : `${id}-hint`}
            />
            <span className="my-page-password-hint" id={`${id}-hint`} role="tooltip">{hint}</span>
            {error && <p className="my-page-password-error" id={`${id}-error`} role="alert">{error}</p>}
          </div>
        );
      })}
      {formError && <p className="my-page-password-error" role="alert">{formError}</p>}
      <button className="my-page-button" type="submit" disabled={submitting}>
        {submitting ? "변경 중…" : "변경하기"}
      </button>
    </form>
  );
}

function MyPage({reloadBooks}) {
  const {user, token, checking, clearAuth} = useAuth();
  const [accountNotice, setAccountNotice] = useState("");
  const [withdrawing, setWithdrawing] = useState(false);
  const [withdrawError, setWithdrawError] = useState("");
  const withdrawingRef = useRef(false);

  function requireLogin(requestToken, notice) {
    if (clearAuth(requestToken)) setAccountNotice(notice);
  }

  async function handleWithdraw() {
    if (!token || withdrawingRef.current) return;
    if (!confirm("회원 탈퇴 시 계정과 등록한 작품이 함께 삭제됩니다. 계속할까요?")) return;
    if (!confirm("탈퇴한 계정과 작품은 복구할 수 없습니다. 정말 탈퇴할까요?")) return;

    withdrawingRef.current = true;
    setWithdrawing(true);
    setWithdrawError("");

    try {
      await withdrawAccount(token);
      requireLogin(token, "회원 탈퇴가 완료되었습니다.");
      void reloadBooks();
    } catch (error) {
      if (error?.cause?.status === 401) {
        requireLogin(token, "로그인이 만료됐어요. 다시 로그인한 뒤 탈퇴해 주세요.");
      } else {
        setWithdrawError("회원 탈퇴 중 오류가 발생했어요. 다시 시도해 주세요.");
      }
    } finally {
      withdrawingRef.current = false;
      setWithdrawing(false);
    }
  }

  if (!checking && !user) return <Navigate to="/login" replace state={{accountNotice}} />;

  return (
    <>
      <Header />
      <main className="my-page">
        <div className="my-page-content">
          <h1>마이페이지</h1>
          {checking ? (
            <p role="status">회원 정보를 확인하고 있어요.</p>
          ) : (
            <>
              <section className="my-page-card" aria-labelledby="my-page-account-title">
                <h2 id="my-page-account-title">내 계정</h2>
                <dl>
                  <dt>아이디</dt>
                  <dd>{user.userId}</dd>
                </dl>

                <details className="my-page-password">
                  <summary>
                    <span>비밀번호</span>
                    <span className="my-page-password-toggle">비밀번호 수정</span>
                  </summary>
                  <PasswordChangeForm token={token} onReauthenticate={requireLogin} />
                </details>
              </section>

              <div className="my-page-account-actions">
                <button
                  className="my-page-button my-page-withdraw"
                  type="button"
                  onClick={handleWithdraw}
                  disabled={withdrawing}>
                  {withdrawing ? "탈퇴 처리 중..." : "회원 탈퇴"}
                </button>
              </div>
              {withdrawError && <p role="alert">{withdrawError}</p>}
            </>
          )}
        </div>
      </main>
      <Footer />
    </>
  );
}

export default MyPage;
