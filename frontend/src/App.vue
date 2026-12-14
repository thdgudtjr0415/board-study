<script setup>
import { ref } from 'vue';

// 토큰
const token = ref('')
// 게시물 제목, 내용
const title = ref('')
const content = ref('')

//에러 메시지
const message = ref('')

// 로그인
const loginId = ref('')
const pwd = ref('')

const page = ref(1)
const totalPages = ref(1)

// 현재 수정중인 memberId
const editId = ref(null)


// 이미지
const imageName = ref(null)




// 여기서 stringify는 자바스크립트 객체를 JSON문자열로 바꿔줌

// 로그인
// test1, tmpmember
async function login() {
  const res = await fetch('http://localhost:8080/auth/login', {
    method: 'POST',
    headers: {'Content-Type': 'application/json'},
    body: JSON.stringify({ loginId : loginId.value, pwd : pwd.value })
  })

  const n = res.status
  if(n === 401){
    message.value = '아이디, 비밀번호가 맞지 않습니다.'
    return
  }else if(n >= 500){
    message.value = '잠시후 다시 시도해주세요.'
    return
  }else if(!res.ok){
    message.value = '입력을 확인해주세요.'
    return
  }
  // 메시지 비워주기
  message.value = ''

  const data = await res.json() // 만약 에러나면 여기서 멈추기 때문에 if를 위로 올리기
  token.value = data.accessToken
  console.log(data)
}

// 게시물 목록 가져옴
// 이때 get method는 생략 가능 
const posts = ref([]); // 이건 목록 배열이라서 []

async function loadPosts() {
  const res = await fetch(`http://localhost:8080/posts?page=${page.value}`)
  const data = await res.json()
  posts.value = data.posts
  totalPages.value = data.totalPages
} 

// 게시글 상세 보기
const selectedPost = ref(null)
// 글 상세
async function loadPost(id){
  const res = await fetch(`http://localhost:8080/posts/${id}`,{
    headers: {
      'Authorization': `Bearer ${token.value}`
    }
  })
  const data = await res.json()
  selectedPost.value = data
}

// 다음 페이지
async function nextPage() {
  page.value = page.value + 1
  await loadPosts()
}
// 이전 페이지
async function prevPage() {
  page.value = page.value - 1
  await loadPosts()
}

// 게시글 작성
async function createPost(){
  const res = await fetch('http://localhost:8080/posts', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token.value}`    // 여기 value 꼭 붙어여함, script 부분이니까 꺼내서 쓰기
    },
    body: JSON.stringify({
      title : title.value,
      content: content.value,
      imageName : imageName.value
    })
  })

  // 여기서 value 는 ref로 만든 객체들을 사용할때 사용
  const n = res.status
  if(n === 401){
    message.value = '로그인이 필요합니다.'
    return
  }else if(n >= 500){
    message.value = '잠시 후 다시 시도해 주세요.'
    return
  }else if(!res.ok){  // 그외의 .ok -> 성공이 아니면
    message.value = '입력한 내용을 확인해주세요'
    return
  }
  title.value = ''
  content.value = ''
  message.value = ''
  imageName.value = null

  const data = await res.json()
  console.log(data)
  // 이건 함수를 호출하는건데 () 가 있어야 제대로 호출됨, 없으면 그냥 그 함수를 가르키는 것뿐
  await loadPosts() 
}

async function uploadImage(event){
  const file = event.target.files[0]

  const form = new FormData()
  form.append("file", file)
  const maxSize = 5 * 1024 * 1024
  if(file.size > maxSize){
    message.value ='이미지 파일이 너무 큽니다.(5MB 이하)'
    return
  }

  const res = await fetch("http://localhost:8080/images",{
    method : 'POST',
    headers : {
      'Authorization' : `Bearer ${token.value}`
    },
    body : form
  })
  
  console.log(file)
  console.log(res.status)

  const n = res.status
  if(n === 401){
    message.value = '로그인이 필요합니다.'
    return
  }else if(n === 400){
    message.value = '이미지가 올바르지 않습니다.(빈파일, 확장자, 종류)'
    return
  }else if(n === 413){
    message.value = '이미지가 너무 큽니다.(5MB 이하)'
    return
  }else if(n >= 500){
    message.value = '잠시후 다시 시도해주세요'
    return
  }else if(!res.ok){
    message.value = '잠시후 다시시도해주세요'
    return
  }
  const fileImageName = await res.text()
  imageName.value = fileImageName
  message.value = '' // 만약 실패 문구들 잇었으면 비워주기
  console.log(imageName.value)
}

// 글 수정
  // 1) editId 상자에 이 글의 id를 기억하기
  // 2) title 입력칸 상자에 이 글의 제목 넣기
  // 3) content 입력칸 상자에 이 글의 내용 넣기
function editPost(post){
  editId.value = post.id
  title.value = post.title
  content.value = post.content
  imageName.value = post.imageName
}

async function updatePost(){
  const res = await fetch(`http://localhost:8080/posts/${editId.value}`,{
    method : 'PUT',
    headers : {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token.value}`
    },
    body : JSON.stringify({
      title : title.value,
      content : content.value,
      imageName : imageName.value
    })
  })
  const n = res.status
  if(n === 401){
    message.value = '로그인이 필요합니다.'
    return
  }else if(n === 400){
    message.value = '입력이 잘못되었습니다.'
    return
  }else if(n === 403){
    message.value = '해당 게시글은 본인의 게시글이 아닙니다.'
    return
  }else if(n === 404){
    message.value = '게시글이 없습니다.'
    return
  }else if(n >= 500){
    message.value = '수정하지 못했습니다. 잠시후 다시 시도해주세요.'
    return
  }else if(!res.ok){
    message.value = '수정하지 못했습니다. 입력한 내용을 확인해주세요.'
    return
  }else{
    message.value = '게시글이 수정되었습니다.'
    title.value = ''
    content.value = ''
    editId.value = null
    imageName.value = null
    await loadPosts()
  }
}


// 게시물 지우기
async function deletePost(id){
  const res = await fetch(`http://localhost:8080/posts/${id}`, {
    method: 'DELETE',
    headers: {
      'Authorization': `Bearer ${token.value}`
      }})

  const n = res.status
  if(n === 401){
    message.value = '로그인이 필요합니다.'
    return 
  }else if(n === 400){
    message.value = '잘못된 요청입니다.'
    return 
  }else if(n === 403){
    message.value = '해당 게시글은 본인의 게시글이 아닙니다.'
    return 
  }else if(n === 404){
    message.value = '게시글이 없습니다.'
    return 
  }else if(n >= 500){
    message.value = '삭제하지 못했습니다. 잠시 후 다시 시도해 주세요.'
    return 
  }else if(!res.ok){
    message.value = '삭제하지 못했습니다. 다시 시도해 주세요.'
    return 
  }else {
    message.value = '게시글이 삭제되었습니다.'
    await loadPosts()
  }
}


</script>

<template>
  <main class="board">
    <header class="top">
      <h1>게시판</h1>
      <div class="login">
        <input v-model="loginId" placeholder="아이디">
        <input v-model="pwd" type="password" placeholder="비밀번호">
        <button @click="login">로그인</button>
        <span class="status" :class="{ on: token }">{{ token ? '로그인됨' : '로그인 전' }}</span>
      </div>
    </header>

    <p v-if="message" class="message">{{ message }}</p>

    <div class="post-form">
      <label>
        <span>제목</span>
        <input v-model="title">
      </label>
      <label>
        <span>내용</span>
        <textarea v-model="content" rows="5"></textarea>
      </label>
      <label>
        <span>이미지</span>
        <input type="file" accept=".jpg,.jpeg,.png" @change="uploadImage">
      </label>
      <div class="actions">
        <button class="primary" @click="createPost">게시글 생성</button>
        <button @click="updatePost">게시글 수정</button>
      </div>
    </div>

    <section class="card">
      <div class="list-head">
        <h2>글 목록</h2>
        <button @click="loadPosts">목록 불러오기</button>
      </div>
      <ul>
        <li v-for="post in posts">
          <span class="post-title">{{ post.title }}</span>
          <button @click="loadPost(post.id)">보기</button>
          <button @click="editPost(post)">수정</button>
          <button class="danger" @click="deletePost(post.id)">삭제</button>
        </li>
      </ul>
      <div class="pager">
        <button @click="prevPage" :disabled="page <= 1">이전</button>
        <span>{{ page }} 페이지</span>
        <button @click="nextPage" :disabled="totalPages <= page">다음</button>
      </div>
    </section>

    <article v-if="selectedPost" class="card">
      <h2>{{ selectedPost.title }}</h2>
      <p class="meta">작성자 {{ selectedPost.authorName }} · 조회수 {{ selectedPost.viewCount }}</p>
      <p class="body">{{ selectedPost.content }}</p>
      <img v-if="selectedPost.imageName" :src="`http://localhost:8080/images/${selectedPost.imageName}`">
    </article>
  </main>
</template>

<style>
body {
  margin: 0;
  background: #f4f5f7;
  color: #1f2328;
  font-family: 'Pretendard', 'Malgun Gothic', sans-serif;
}
</style>

<style scoped>
.board { max-width: 720px; margin: 0 auto; padding: 24px 16px 48px; }

.top { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px; }
h1 { font-size: 24px; margin: 0; }
h2 { font-size: 18px; margin: 0; }
.login { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; }
.login input { width: 130px; }
.status { font-size: 13px; color: #6b7280; }
.status.on { color: #15803d; font-weight: 600; }

input, textarea { font: inherit; padding: 6px 10px; border: 1px solid #d0d7de; border-radius: 6px; background: #fff; }
button { font: inherit; font-size: 14px; padding: 6px 14px; border: 1px solid #d0d7de; border-radius: 6px; background: #fff; cursor: pointer; }
button:hover:not(:disabled) { background: #eef1f4; }
button:disabled { opacity: 0.4; cursor: default; }
button.primary { background: #2563eb; border-color: #2563eb; color: #fff; }
button.primary:hover { background: #1d4ed8; }
button.danger { color: #b91c1c; }

.message { padding: 10px 14px; border-radius: 6px; background: #fff7e6; border: 1px solid #f5d48a; }

.post-form, .card { margin-top: 16px; padding: 20px; background: #fff; border: 1px solid #e5e7eb; border-radius: 10px; }
.post-form { display: flex; flex-direction: column; gap: 12px; }
.post-form label { display: grid; grid-template-columns: 60px 1fr; align-items: start; gap: 8px; }
.post-form textarea { resize: vertical; }
.actions { display: flex; justify-content: flex-end; gap: 8px; }

.list-head { display: flex; justify-content: space-between; align-items: center; }
ul { list-style: none; margin: 12px 0; padding: 0; }
li { display: flex; align-items: center; gap: 6px; padding: 10px 0; border-bottom: 1px solid #eef0f2; }
.post-title { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.pager { display: flex; justify-content: center; align-items: center; gap: 12px; font-size: 14px; }

.meta { font-size: 13px; color: #6b7280; }
.body { white-space: pre-wrap; }
img { max-width: 100%; border-radius: 8px; }
</style>
