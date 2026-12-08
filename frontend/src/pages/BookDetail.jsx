import {useRef, useState} from "react";
import {useParams, useNavigate} from "react-router-dom";
import {useBookDetail, useBookLikes} from "../features/books/hooks/useBooks.js";
import {useAuth} from "../features/auth/hooks/useAuth.js";
import {canModifyBook} from "#src/utils/roles.js";

import Header from "../components/Header.jsx";
import Footer from "../components/Footer.jsx";
import BookLikeButton from "../features/books/components/BookLikeButton.jsx";
import BookContentPager from "../features/books/components/BookContentPager.jsx";
import CoverImage from "../features/books/components/CoverImage.jsx";

/** @import { BookListState } from '../features/books/hooks/useBooks.js' */

import "../styles/BookDetail.css";

/**
 * 작품 상세 페이지 : 한 권은 useBookDetail 로 불러오고, 삭제는 App 의 목록 훅 함수를 받아 씁니다
 * (그래야 삭제 결과가 목록 페이지에 바로 반영됨). 수정, 표지 변경은 수정 페이지 (/books/:id/edit) 에서
 * @param {{ removeBook: BookListState['removeBook'] }} props
 */
function BookDetail({removeBook}) {
  const {id} = useParams();
  const navigate = useNavigate();
  const likes = useBookLikes();

  const {user, token, clearAuth} = useAuth();
  const {book, loading, error} = useBookDetail(id ?? "", token);
  const [deleting, setDeleting] = useState(false);
  const deletingRef = useRef(false);

  if (loading || (!book && !error)) {
    return <p>작품을 불러오는 중입니다.</p>;
  }

  if (error || !book) {
    return <p>{error || "작품을 찾을 수 없습니다."}</p>;
  }

  // 수정, 삭제 버튼은 관리자이거나 책 주인일 때만 (서버 requireOwner 와 같은 함수, 실제 막는 건 서버)
  const canModify = canModifyBook(user, book);

  // 작품 삭제
  const handleDelete = async () => {
    if (deletingRef.current) return;
    if (!confirm(`"${book.title}"을(를) 삭제할까요?`)) return;
    if (!confirm("삭제한 작품은 복구할 수 없습니다. 정말 삭제할까요?")) return;

    deletingRef.current = true;
    setDeleting(true);
    try {
      await removeBook(book.id);
      alert("작품이 삭제되었습니다.");
      navigate("/main");
    } catch (error) {
      switch (error?.cause?.status) {
        case 401:
          if (clearAuth(token)) alert("로그인이 만료됐어요. 다시 로그인한 뒤 삭제해 주세요.");
          break;
        case 403:
          alert("이 작품을 삭제할 권한이 없습니다.");
          break;
        case 404:
          alert("삭제할 작품을 찾을 수 없어요. 작품 목록을 확인해 주세요.");
          break;
        default:
          alert("작품 삭제 중 오류가 발생했어요. 다시 시도해 주세요.");
      }
    } finally {
      deletingRef.current = false;
      setDeleting(false);
    }
  };

  return (
    <>
      <Header />

      <main className="book-detail-page">
        <div className="book-detail-layout">
          {/* 왼쪽: 책 표지 */}
          <section className="book-detail-left">
            <div className="book-detail-cover">
              <CoverImage
                sources={[book.coverImageUrl]}
                alt={`${book.title} 표지`}
                fallback={<div className="book-detail-no-cover">표지 없음</div>}
              />
            </div>

            {canModify && (
              <div className="book-detail-actions">
                <button
                  type="button"
                  onClick={() => navigate(`/books/${id}/edit`)}>
                  수정
                </button>

                <button type="button" onClick={handleDelete} disabled={deleting}>
                  {deleting ? "삭제 중..." : "삭제"}
                </button>
              </div>
            )}
          </section>

          {/* 오른쪽: 작품 상세 정보 */}
          <section className="book-detail-right">
            <div className="book-detail-top">
              <div className="book-detail-meta">
                <h1>{book.title}</h1>
                <p>{book.author}</p>
                <p>{book.createdAt?.slice(0, 10)} 등록</p>
                <p>{book.updatedAt?.slice(0, 10)} 수정</p>
              </div>

              <div className="book-detail-reactions">
                <span>구독 +</span>
                <BookLikeButton book={book} likes={likes} />
              </div>
            </div>

            <div className="book-detail-section">
              <h2>작품 소개</h2>
              <p>{book.description || "작품 소개가 없습니다."}</p>
            </div>

            <div className="book-detail-section">
              <h2>작품 내용</h2>
              <BookContentPager key={book.id} content={book.content} />
            </div>
          </section>
        </div>
      </main>

      <Footer />
    </>
  );
}

export default BookDetail;
