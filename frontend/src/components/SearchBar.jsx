import {useState} from "react";
import "../styles/SearchBar.css";

function SearchBar({onSearch, allowAuthorIdSearch = true}) {
  const [keyword, setKeyword] = useState("");
  const [field, setField] = useState("titleAuthor");
  const searchingById = field === "userId";

  const handleSearch = (e) => {
    e.preventDefault();
    onSearch({q: keyword.trim(), field});
  };

  return (
    <form className="search-bar" onSubmit={handleSearch}>
      {allowAuthorIdSearch && (
        <select aria-label="작품 검색 기준" value={field} onChange={(e) => setField(e.target.value)}>
          <option value="titleAuthor">제목·작가명</option>
          <option value="userId">작가 아이디</option>
        </select>
      )}
      <input
        type="text"
        aria-label={searchingById ? "작가 아이디" : "제목 또는 작가명"}
        placeholder={searchingById ? "작가 아이디 입력" : "제목, 작가명을 검색하세요."}
        value={keyword}
        onChange={(e) => setKeyword(e.target.value)}
      />

      <button type="submit" aria-label="검색">
        <svg
          width="28"
          height="28"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="2"
          strokeLinecap="round">
          <circle cx="11" cy="11" r="7" />
          <path d="m20 20-4-4" />
        </svg>
      </button>
    </form>
  );
}

export default SearchBar;
