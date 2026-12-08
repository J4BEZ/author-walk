/** @import { BookView } from '../types.js' */
import "#src/styles/BookLikeButton.css";

/** @param {{ book: BookView, likes: ReturnType<typeof import('../hooks/useBooks.js').useBookLikesState> }} props */
function BookLikeButton({book, likes}) {
  const {liked, likes: count} = likes.getBookLike(book);

  const handleClick = async () => {
    if (!likes.canLike) {
      alert("로그인한 뒤 좋아요를 눌러 주세요.");
      return;
    }

    try {
      await likes.likeBook(book.id);
    } catch (error) {
      const status = error?.cause?.status;
      if (status === 401) {
        alert("로그인이 만료됐어요. 다시 로그인한 뒤 좋아요를 눌러 주세요.");
      } else if (status === 403) {
        alert("이 작품에 좋아요를 누를 권한이 없어요.");
      } else if (status === 404) {
        alert("작품을 찾을 수 없어요. 작품 목록을 확인해 주세요.");
      } else if (error instanceof Error && error.name === "TimeoutError") {
        alert("서버 응답 시간이 초과됐어요. 새로고침해서 좋아요 수를 확인해 주세요.");
      } else if (error instanceof TypeError) {
        alert("서버에 연결할 수 없어요. 연결을 확인한 뒤 새로고침해 주세요.");
      } else {
        alert("좋아요 처리 결과를 확인하지 못했어요. 새로고침해서 좋아요 수를 확인해 주세요.");
      }
    }
  };

  return (
    <button
      type="button"
      className="book-like-button"
      disabled={likes.likingIds.has(book.id)}
      onClick={handleClick}
      aria-label={`${book.title} 좋아요 ${count}개`}
      aria-pressed={liked}>
      <span className="book-like-heart" aria-hidden="true" />
      <span className="book-like-count">{count}</span>
    </button>
  );
}

export default BookLikeButton;
