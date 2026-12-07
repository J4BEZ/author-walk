import {useState} from "react";
import {useNavigate} from "react-router-dom";

import Header from "../components/Header.jsx";
import Footer from "../components/Footer.jsx";

import {
  normalizeBookInput,
  validateNewBook,
} from "../features/books/utils/bookValidation.js";
import {countChars} from "#src/utils/validation/text.js";

/** @import { BookListState } from '../features/books/hooks/useBooks.js' */

import "../styles/BookCreate.css";

function alertError(e, fallback) {
  console.error(e);
  alert(e instanceof Error && e.cause === "NOT_OWNER" ? e.message : fallback);
}

function joinErrors(errors) {
  return Object.values(errors).join("\n");
}

/**
 * 작품 등록 페이지 : 등록은 App 의 목록 훅 addBook 으로 (등록한 책이 목록 페이지에 바로 보이도록)
 * @param {{ addBook: BookListState['addBook'] }} props
 */
function BookCreate({addBook}) {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    title: "",
    author: "",
    description: "",
    content: "",
  });

  const [submitting, setSubmitting] = useState(false);

  const handleChange = (e) => {
    const {name, value} = e.target;

    setForm((prev) => ({
      ...prev,
      [name]: value,
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (submitting) return;

    const clean = normalizeBookInput(form);
    const message = joinErrors(validateNewBook(clean));

    if (message) {
      alert(message);
      return;
    }

    setSubmitting(true);

    try {
      const saved = await addBook({
        title: clean.title,
        author: clean.author,
        description: clean.description,
        content: clean.content,
        coverImageUrl: "",
      });

      alert(`등록했습니다 (id ${saved.id})`);
      navigate(`/books/${saved.id}`);
    } catch (e) {
      alertError(e, "등록에 실패했어요");
    } finally {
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
                    id="title"
                    name="title"
                    value={form.title}
                    onChange={handleChange}
                    placeholder="작품 제목을 입력해 주세요"
                  />
                </div>

                <div className="book-create-field">
                  <label htmlFor="author">작가명</label>
                  <input
                    id="author"
                    name="author"
                    value={form.author}
                    onChange={handleChange}
                    aria-describedby="author-hint"
                  />
                  <p id="author-hint" className="book-registration-hint">
                    작품에 공개되는 이름입니다. 필명으로 바꿀 수 있어요.
                  </p>
                </div>

                <div className="book-create-field book-create-description">
                  <label htmlFor="description">작품 소개</label>
                  <textarea
                    id="description"
                    name="description"
                    value={form.description}
                    onChange={handleChange}
                    placeholder="독자에게 작품을 소개해 주세요"
                  />
                </div>
              </div>
            </section>
            <section className="book-create-right">
              <h2><label htmlFor="content">작품 내용</label></h2>
              <textarea
                id="content"
                className="book-create-content"
                name="content"
                value={form.content}
                onChange={handleChange}
                placeholder="여기에 본문을 작성해 주세요"
              />
              <p className="book-create-count">{countChars(form.content)}자</p>
            </section>
          </div>
          <div className="book-registration-actions">
            <button
              type="submit"
              className="book-create-submit"
              disabled={submitting}>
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
