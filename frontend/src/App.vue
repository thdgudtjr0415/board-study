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
async function nextPage() {
  page.value = page.value + 1
  await loadPosts()
}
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
      content: content.value
    })
  })

  // 여기서 value 는 ref로 만든 객체들을 사용할때 사용
  const n = res.status
  if(n === 401){
    message.value = '로그인이 필요합니다.'
    return
  }else if(n === 414){
    message.value = '이미지가 너무 큽니다.'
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

  const data = await res.json()
  console.log(data)
  // 이건 함수를 호출하는건데 () 가 있어야 제대로 호출됨, 없으면 그냥 그 함수를 가르키는 것뿐
  await loadPosts() 
}
// 글 수정
  // 1) editId 상자에 이 글의 id를 기억하기
  // 2) title 입력칸 상자에 이 글의 제목 넣기
  // 3) content 입력칸 상자에 이 글의 내용 넣기
function editPost(post){
  editId.value = post.id
  title.value = post.title
  content.value = post.content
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
      content : content.value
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
  <p>{{ message }}</p>

  <input v-model="loginId">
  <br>
  <input v-model="pwd" type="password">
  <button @click="login">login</button>
  <p>로그인 토큰 : {{ token }}</p>

  <input v-model="title">
  <p>제목 : {{title}}</p>
  <br>
  <input v-model="content">
  <p>내용 : {{content}}</p>
  <br>

  <button @click="createPost">createPost</button>
  <button @click="updatePost">수정 저장</button>
  <br>
  <button @click="loadPosts">loadPosts</button>
  <br>
  <button @click="prevPage" :disabled="page <= 1">이전</button>
  <button @click="nextPage" :disabled="totalPages <= page">다음</button>
  <p>현재 페이지 : {{ page }}</p>
  <ul>
    <li v-for="post in posts">
      {{ post.title }}
      <button @click="editPost(post)">수정</button>
      <button @click="deletePost(post.id)">삭제</button>
    </li>
  </ul>
  <h1>게시판</h1>
  <p>
    Visit <a href="https://vuejs.org/" target="_blank" rel="noopener">vuejs.org</a> to read the documentation
  </p>
</template>

<style scoped></style>
