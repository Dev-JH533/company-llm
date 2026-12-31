create extension if not exists vector;
create extension if not exists pg_trgm;

create table documents (
	id         bigint generated always as identity primary key,
	title      text not null unique,
	created_at timestamptz not null default now()
);

-- 개정본은 새 행으로 쌓는다. 현행 버전은 시행일이 지난 것 중 가장 최근 행이며 조회할 때 정한다(chunks 검색 SQL).
create table document_versions (
	id             bigint generated always as identity primary key,
	document_id    bigint not null references documents (id),
	effective_date date not null,
	created_at     timestamptz not null default now()
);
create index document_versions_current_idx on document_versions (document_id, effective_date desc, id desc);

-- 벡터 차원 1024는 bge-m3에 맞춘 값이다. 임베딩 모델을 바꾸면 모든 문서를 다시 등록해야 한다.
create table chunks (
	id            bigint generated always as identity primary key,
	version_id    bigint not null references document_versions (id) on delete cascade,
	ordinal       int not null,
	article_no    text not null,
	article_title text not null,
	content       text not null,
	embedding     vector(1024) not null
);
create index chunks_version_idx on chunks (version_id);
