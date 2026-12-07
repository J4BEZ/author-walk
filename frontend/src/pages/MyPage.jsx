import {useState} from "react";
import {Navigate} from "react-router-dom";
import Header from "../components/Header.jsx";
import Footer from "../components/Footer.jsx";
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

function PasswordChangeForm() {
  const [errors, setErrors] = useState({});
  const [verified, setVerified] = useState(false);

  function handleChange(e) {
    const {name} = e.target;
    setErrors((previous) => ({
      ...previous,
      [name]: undefined,
      ...(name === "newPassword" && {confirmPassword: undefined}),
    }));
    setVerified(false);
  }

  function handleSubmit(e) {
    e.preventDefault();
    const values = new FormData(e.currentTarget);
    const fieldErrors = {};

    for (const {name} of passwordFields) {
      const message = validatePassword(String(values.get(name) ?? ""));
      if (message) fieldErrors[name] = message;
    }

    if (!fieldErrors.newPassword && !fieldErrors.confirmPassword &&
        values.get("newPassword") !== values.get("confirmPassword")) {
      fieldErrors.confirmPassword = "새 비밀번호가 일치하지 않습니다.";
    }

    setErrors(fieldErrors);
    setVerified(Object.keys(fieldErrors).length === 0);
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
              aria-invalid={Boolean(error)}
              aria-describedby={error ? `${id}-error ${id}-hint` : `${id}-hint`}
            />
            <span className="my-page-password-hint" id={`${id}-hint`} role="tooltip">{hint}</span>
            {error && <p className="my-page-password-error" id={`${id}-error`} role="alert">{error}</p>}
          </div>
        );
      })}
      <button className="my-page-button" type="submit">입력 확인</button>
      {verified && <p className="my-page-password-status" role="status">입력한 비밀번호 형식이 맞아요.</p>}
    </form>
  );
}

function MyPage() {
  const {user, checking} = useAuth();

  if (!checking && !user) return <Navigate to="/login" replace />;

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
                  <PasswordChangeForm />
                </details>
              </section>

              <div className="my-page-account-actions">
                <button className="my-page-button my-page-withdraw" type="button" disabled>회원 탈퇴</button>
              </div>
            </>
          )}
        </div>
      </main>
      <Footer />
    </>
  );
}

export default MyPage;
