import {useRef, useState} from "react";
import {useNavigate} from "react-router-dom";

import Header from "../components/Header.jsx";
import Footer from "../components/Footer.jsx";
import {useAuth} from "../features/auth/hooks/useAuth.js";

import {
  normalizeBookInput,
  validateNewBook,
} from "../features/books/utils/bookValidation.js";
import {countChars} from "#src/utils/validation/text.js";

/** @import { BookListState } from '../features/books/hooks/useBooks.js' */

import "../styles/BookCreate.css";

const BOOK_FIELDS = ["title", "author", "description", "content"];

function FieldError({name, message}) {
  if (!message) return null;
  return <p id={`${name}-error`} className="book-registration-error" role="alert">{message}</p>;
}

/**
 * 작품 등록 페이지 : 등록은 App 의 목록 훅 addBook 으로 (등록한 책이 목록 페이지에 바로 보이도록)
 * @param {{ addBook: BookListState['addBook'] }} props
 */
function BookCreate({addBook}) {
  const navigate = useNavigate();
  const {user, token, checking, clearAuth} = useAuth();

  const [form, setForm] = useState({
    title: "",
    author: null,
    description: "",
    content: "",
  });
  const author = form.author ?? user?.userId ?? "";

  const [submitting, setSubmitting] = useState(false);
  const submittingRef = useRef(false);
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState("");

  const handleChange = (event) => {
    const {name, value} = event.target;
    setForm((previous) => ({...previous, [name]: value}));
    setFieldErrors((previous) => ({...previous, [name]: undefined}));
    setSubmitError("");
  };

  const getFieldProps = (name, hintId) => {
    const errorId = fieldErrors[name] ? `${name}-error` : undefined;
    return {
      id: name,
      name,
      value: name === "author" ? author : form[name],
      onChange: handleChange,
      disabled: submitting,
      "aria-invalid": Boolean(errorId),
      "aria-describedby": [hintId, errorId].filter(Boolean).join(" ") || undefined,
    };
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    if (checking || submittingRef.current) return;
    setSubmitError("");
    setFieldErrors({});
    if (!token) {
      setSubmitError("로그인한 뒤 작품을 등록해 주세요.");
      return;
    }

    const clean = normalizeBookInput({...form, author});
    const validationErrors = validateNewBook(clean);
    if (Object.keys(validationErrors).length > 0) {
      setFieldErrors(validationErrors);
      return;
    }

    submittingRef.current = true;
    setSubmitting(true);

    try {
      const saved = await addBook(clean);
      alert("작품이 등록되었습니다.");
      navigate(`/books/${saved.id}`);
    } catch (error) {
      const {status, errors} = error.cause ?? {};
      if (status === 400) {
        const knownErrors = Object.fromEntries(BOOK_FIELDS
          .filter((field) => typeof errors?.[field] === "string" && errors[field].trim())
          .map((field) => [field, errors[field]]));
        setFieldErrors(knownErrors);
        if (Object.keys(knownErrors).length === 0) {
          setSubmitError(error.message || "입력 내용을 확인해 주세요.");
        }
      } else if (status === 401) {
        if (clearAuth(token)) setSubmitError("로그인이 만료됐어요. 다시 로그인해 주세요.");
      } else {
        setSubmitError("등록 결과를 확인하지 못했어요. 작품 목록을 먼저 확인해 주세요.");
      }
    } finally {
      submittingRef.current = false;
      setSubmitting(false);
    }
  };

  return (
    <>
      <Header />

      <main className="book-create-page book-registration">
        <form className="book-registration-form" onSubmit={handleSubmit}>
          <h1 className="book-registration-title">작품 등록</h1>
          <div className="book-create-layout">
            <section className="book-create-left" aria-label="작품 정보">
              <div className="book-create-info">
                <div className="book-create-field">
                  <label htmlFor="title">작품 제목</label>
                  <input
                    {...getFieldProps("title")}
                    placeholder="작품 제목을 입력해 주세요"
                  />
                  <FieldError name="title" message={fieldErrors.title} />
                </div>

                <div className="book-create-field">
                  <label htmlFor="author">작가명</label>
                  <input {...getFieldProps("author", "author-hint")} />
                  <p id="author-hint" className="book-registration-hint">
                    작품에 공개되는 이름입니다. 필명으로 바꿀 수 있어요.
                  </p>
                  <FieldError name="author" message={fieldErrors.author} />
                </div>

                <div className="book-create-field book-create-description">
                  <label htmlFor="description">작품 소개 (선택)</label>
                  <textarea
                    {...getFieldProps("description")}
                    placeholder="독자에게 작품을 소개해 주세요"
                  />
                  <FieldError name="description" message={fieldErrors.description} />
                </div>
              </div>
            </section>
            <section className="book-create-right">
              <h2><label htmlFor="content">작품 내용</label></h2>
              <textarea
                {...getFieldProps("content")}
                className="book-create-content"
                placeholder="여기에 본문을 작성해 주세요"
              />
              <FieldError name="content" message={fieldErrors.content} />
              <p className="book-create-count">{countChars(form.content)}자</p>
            </section>
          </div>
          <div className="book-registration-actions">
            {submitError && <p className="book-registration-error" role="alert">{submitError}</p>}
            <button
              type="submit"
              className="book-create-submit"
              disabled={checking || submitting}>
              {submitting ? "등록 중..." : "작품 등록"}
            </button>
          </div>
        </form>
      </main>

      <Footer />
    </>
  );
}

export default BookCreate;
