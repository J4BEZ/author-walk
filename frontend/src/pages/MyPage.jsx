import {Navigate} from "react-router-dom";
import Header from "../components/Header.jsx";
import Footer from "../components/Footer.jsx";
import {useAuth} from "../features/auth/hooks/useAuth.js";
import "../styles/MyPage.css";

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
                  <div className="my-page-password-fields">
                    <label htmlFor="my-page-current-password">현재 비밀번호</label>
                    <div className="my-page-password-check">
                      <input id="my-page-current-password" type="password" autoComplete="current-password" />
                      <button className="my-page-button" type="button" disabled>확인</button>
                    </div>

                    <fieldset disabled>
                      <legend>새 비밀번호 설정</legend>
                      <p>현재 비밀번호를 확인한 뒤 새 비밀번호를 입력할 수 있어요.</p>
                      <label htmlFor="my-page-new-password">새 비밀번호</label>
                      <input id="my-page-new-password" type="password" autoComplete="new-password" />
                      <label htmlFor="my-page-confirm-password">새 비밀번호 확인</label>
                      <input id="my-page-confirm-password" type="password" autoComplete="new-password" />
                      <button className="my-page-button" type="button">변경하기</button>
                    </fieldset>
                  </div>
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
