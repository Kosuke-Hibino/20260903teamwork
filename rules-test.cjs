// Run with firebase emulators:exec --project demo-foodlink --only firestore,storage "node rules-test.cjs"
const assert = require('node:assert/strict');
const project = 'demo-foodlink';
const db = 'http://127.0.0.1:8080/v1/projects/' + project + '/databases/(default)/documents';
const storage = 'http://127.0.0.1:9199/v0/b/' + project + '.firebasestorage.app/o';
const encode = x => Buffer.from(JSON.stringify(x)).toString('base64url');
const now = Math.floor(Date.now()/1000);
const headers = uid => uid ? {Authorization: 'Bearer ' + encode({alg:'none',typ:'JWT'})+'.'+encode({
  aud:project,iss:'https://securetoken.google.com/'+project, sub:uid,user_id:uid,iat:now,exp:now+3600,
  auth_time:now,firebase:{sign_in_provider:'password'}
})+'.'} : {};
async function check(name, response, allowed) {
  const r = await response;
  assert(allowed ? r.ok : r.status===403 || r.status===401, name+' '+r.status+' '+(await r.text()).slice(0,300));
  console.log('PASS', name);
}
const value = x => typeof x === 'string' ? {stringValue:x} : typeof x === 'boolean' ? {booleanValue:x}
  : Array.isArray(x) ? {arrayValue:{values:x.map(value)}} : {integerValue:String(x)};
function create(path,data,uid='alice',timestamps=['createdAt','updatedAt']) {
  const fields = Object.fromEntries(Object.entries(data).map(([k,v])=>[k,value(v)]));
  return fetch(db+':commit',{method:'POST',headers:{...headers(uid),'Content-Type':'application/json'},
    body:JSON.stringify({writes:[{update:{name:db.split('/v1/')[1]+'/'+path,fields},
    updateTransforms:timestamps.map(fieldPath=>({fieldPath,setToServerValue:'REQUEST_TIME'}))}]})});
}
const get = (path,uid,method='GET') => fetch(db+'/'+path,{method,headers:headers(uid)});
const upload = (name,uid='alice',size=20,type='image/jpeg') => fetch(storage+'?name='+encodeURIComponent('post_images/alice/p/'+name),
  {method:'POST',headers:{...headers(uid),'Content-Type':type,'X-Goog-Upload-Protocol':'raw'},body:Buffer.alloc(size)});
(async()=>{
  const profile={accountId:'alice',publicProfile:true,snsUrl:'',displayName:'テスト',bio:'',photoUrl:'',residenceCountryCode:'JP',onboardingCompleted:true};
  const pathOf = path => db.split('/v1/')[1]+'/'+path;
  const commit = (uid,writes) => fetch(db+':commit',{method:'POST',headers:{...headers(uid),'Content-Type':'application/json'},
    body:JSON.stringify({writes})});
  const put = (path,data,keys=[]) => ({update:{name:pathOf(path),
    fields:Object.fromEntries(Object.entries(data).map(([k,v])=>[k,value(v)]))},
    updateTransforms:keys.map(fieldPath=>({fieldPath,setToServerValue:'REQUEST_TIME'}))});
  const signup = (uid,handle) => commit(uid,[put('handles/'+handle,{uid}),
    put('users/'+uid,{...profile,accountId:handle},['createdAt','updatedAt'])]);
  await check('no unreserved ID',create('users/alice',profile),false);
  await check('create profile',signup('alice','alice'),true);
  await check('unique handle',signup('bob','alice'),false);
  await check('second user',signup('bob','bob'),true);
  await check('handle not transferable',get('handles/alice','bob','DELETE'),false);
  await check('profile and handle stay linked',get('handles/alice','alice','DELETE'),false);
  await check('follow',create('follows/alice_bob',{followerId:'alice',targetUserId:'bob'},'alice',['createdAt']),true);
  await check('guest cannot read follows',get('follows/alice_bob'),false);
  await check('member can read follows',get('follows/alice_bob','bob'),true);
  await check('self follow',create('follows/bob_bob',{followerId:'bob',targetUserId:'bob'},'bob',['createdAt']),false);
  const legacy = {displayName:'old',residenceCountryCode:'JP',onboardingCompleted:true};
  await check('seed legacy profile in emulator',fetch(db+'/users/legacy',{
    method:'PATCH',headers:{Authorization:'Bearer owner','Content-Type':'application/json'},
    body:JSON.stringify({fields:put('users/legacy',legacy).update.fields})}),true);
  await check('legacy profile hidden from guest',get('users/legacy'),false);
  await check('legacy profile accessible to owner',get('users/legacy','legacy'),true);
  await check('guest public profile',get('users/alice'),true);
  await check('private field',create('users/bob',{...profile,email:'private'},'bob'),false);
  await check('guest favorites',get('favorites/alice/items/p'),false);
  await check('users enumeration',get('users','alice'),false);
  const post={schemaVersion:2,authorId:'alice',title:'料理',story:'',countryCodes:['JP'],servings:1,
    status:'published',visibility:'public',ingredients:[],steps:[],hasRecipe:false,
    imageUrls:['https://firebasestorage.googleapis.com/v0/b/hello-world-bdbcc.firebasestorage.app/o/post_images%2Falice%2Fp%2Fmain.jpg?alt=media']};
  await check('publish',create('posts/p',post),true);
  const edit = (path,fields,uid) => fetch(db+':commit',{method:'POST',headers:{...headers(uid),'Content-Type':'application/json'},
    body:JSON.stringify({writes:[{update:{name:db.split('/v1/')[1]+'/'+path,fields},
      updateMask:{fieldPaths:Object.keys(fields)},updateTransforms:[{fieldPath:'updatedAt',setToServerValue:'REQUEST_TIME'}]}]})});
  await check('no country needed',edit('posts/p',{countryCodes:value([])},'alice'),true);
  await check('no multiple countries',edit('posts/p',{countryCodes:value(['JP','US'])},'alice'),false);
  await check('valid country',edit('posts/p',{countryCodes:value(['JP'])},'alice'),true);
  const changeHandle = (uid, oldId, newId, releaseOld) => {
    const user = put('users/'+uid,{accountId:newId},['updatedAt']);
    user.updateMask = {fieldPaths:['accountId']};
    const writes = [put('handles/'+newId,{uid}),user];
    if (releaseOld) writes.push({delete:pathOf('handles/'+oldId)});
    return commit(uid,writes);
  };
  await check('cannot hold two handles',changeHandle('bob','bob','new_bob',false),false);
  await check('rename handle',changeHandle('bob','bob','new_bob',true),true);
  await check('released handle available',signup('dana','bob'),true);
  await check('occupied handle unavailable',changeHandle('bob','new_bob','alice',true),false);
  await check('profile edit',edit('users/alice',{bio:value('test')},'alice'),true);
  await check('sns link',edit('users/alice',{snsUrl:value('https://example.com/me')},'alice'),true);
  await check('unsafe link',edit('users/alice',{snsUrl:value('javascript:bad')},'alice'),false);
  await check('post edit',edit('posts/p',{story:value('test'),tips:value('cool')},'alice'),true);
  await check('tips too long',edit('posts/p',{tips:value('a'.repeat(1001))},'alice'),false);
  const review={publicReview:true,authorId:'bob',sourcePostId:'p',body:'おいしかった',rating:5,imageUrl:''};
  await check('review',create('madeItPosts/test',review,'bob',['createdAt']),true);
  await check('guest review read',get('madeItPosts/test'),true);
  await check('foreign review deletion',get('madeItPosts/test','alice','DELETE'),false);
  const {rating,...comment}=review;
  await check('review without stars',create('madeItPosts/comment',comment,'bob',['createdAt']),true);
  await check('zero rating',create('madeItPosts/zero',{...review,rating:0},'bob',['createdAt']),false);
  await check('stars without comment',create('madeItPosts/stars',{...review,body:''},'bob',['createdAt']),false);
  await check('bad rating',create('madeItPosts/bad',{...review,rating:6},'bob',['createdAt']),false);
  await check('missing source',create('madeItPosts/missing',{...review,sourcePostId:'gone'},'bob',['createdAt']),false);
  await check('own dish review',create('madeItPosts/own',{...review,authorId:'alice'},'alice',['createdAt']),false);
  await check('guest review creation',create('madeItPosts/guest',review,null,['createdAt']),false);
  await check('guest can see recipe',get('posts/p'),true);
  await check('guest cannot publish',create('posts/p2',post,null),false);
  await check('post extra field',edit('posts/p',{other:value('test')},'alice'),false);
  await check('favorite',create('favorites/bob/items/p',{postId:'p'},'bob',['createdAt']),true);
  await check('foreign favorites',get('favorites/bob/items/p','alice'),false);
  await check('blocks disabled',create('blocks/alice/users/bob',{blockedUserId:'bob'},'alice',['createdAt']),false);
  await check('reports disabled',get('reports/alice/items/comment_c','alice'),false);
  await check('foreign edit',create('posts/p',post,'bob'),false);
  await check('foreign delete',get('posts/p','bob','DELETE'),false);
  await check('public post',get('posts/p','bob'),true);
  await check('comments disabled',create('posts/p/comments/c',{authorId:'bob',body:'ok'},'bob'),false);
  await check('unbounded feed',get('posts','bob'),false);
  const query = {from:[{collectionId:'posts'}],where:{compositeFilter:{op:'AND',filters:
    [['schemaVersion',2],['status','published'],['visibility','public'],['countryCodes','JP']].map(([fieldPath,v])=>
      ({fieldFilter:{field:{fieldPath},op:fieldPath==='countryCodes'?'ARRAY_CONTAINS':'EQUAL',value:value(v)}}))}},
    orderBy:[{field:{fieldPath:'createdAt'},direction:'DESCENDING'}],limit:20};
  await check('country page',fetch(db+':runQuery',{method:'POST',headers:{...headers('bob'),'Content-Type':'application/json'},
    body:JSON.stringify({structuredQuery:query})}),true);
  const run = (q,uid) => fetch(db+':runQuery',{method:'POST',headers:{...headers(uid),'Content-Type':'application/json'},
    body:JSON.stringify({structuredQuery:q})});
  const lookup = (collectionId,fieldPath,v,allDescendants=false) => ({
    from:[{collectionId,allDescendants}],where:{fieldFilter:{field:{fieldPath},op:'EQUAL',value:value(v)}},limit:20});
  await check('guest feed',run(query),true);
  await check('guest cannot list follows',run(lookup('follows','targetUserId','bob')),false);
  await check('member can list follows',run(lookup('follows','targetUserId','bob'),'alice'),true);
  await check('guest user search',run(lookup('users','publicProfile',true)),true);
  await check('only public reviews',run(lookup('madeItPosts','publicReview',true)),true);
  await check('comment query disabled',run(lookup('comments','authorId','bob',true),'bob'),false);
  await check('other comments for deletion',run(lookup('comments','authorId','bob',true),'alice'),false);
  await check('cooking time and difficulty',edit('posts/p',{cookingTime:value('30分'),difficulty:value('普通 ★★☆')},'alice'),true);
  await check('cooking time too long',edit('posts/p',{cookingTime:value('a'.repeat(101))},'alice'),false);
  await check('publish with likes',create('posts/r',{...post,likeCount:5,
    imageUrls:[post.imageUrls[0].replace('%2Fp%2F','%2Fr%2F')]}),false);
  const total = (n,id='p') => ({update:{name:pathOf('posts/'+id),fields:{likeCount:value(n)}},updateMask:{fieldPaths:['likeCount']}});
  const like = (uid,id='p',owner=uid) => put('likes/'+uid+'_'+id,{userId:owner,postId:id},['createdAt']);
  const unlike = (uid,id='p') => ({delete:pathOf('likes/'+uid+'_'+id)});
  await check('like without total',commit('bob',[like('bob')]),false);
  await check('total without like',commit('bob',[total(1)]),false);
  await check('like counted twice',commit('bob',[like('bob'),total(2)]),false);
  await check('guest like',commit(null,[like('bob'),total(1)]),false);
  await check('own dish like',commit('alice',[like('alice'),total(1)]),false);
  await check('like for someone else',commit('dana',[like('bob'),total(1)]),false);
  await check('like',commit('bob',[like('bob'),total(1)]),true);
  await check('second like by same member',commit('bob',[like('bob'),total(2)]),false);
  await check('like by another member',commit('dana',[like('dana'),total(2)]),true);
  await check('like with other changes',commit('charlie',[like('charlie'),{update:{name:pathOf('posts/p'),
    fields:{likeCount:value(3),title:value('x')}},updateMask:{fieldPaths:['likeCount','title']}}]),false);
  await check('author cannot set total',edit('posts/p',{likeCount:value(99)},'alice'),false);
  await check('author can still edit',edit('posts/p',{story:value('after likes')},'alice'),true);
  await check('own like',get('likes/bob_p','bob'),true);
  await check('own missing like',fetch(db+'/likes/charlie_p',{headers:headers('charlie')}).then(r=>({ok:r.status===404,status:r.status,text:()=>r.text()})),true);
  await check('foreign like hidden',get('likes/bob_p','alice'),false);
  await check('guest cannot read likes',get('likes/bob_p'),false);
  await check('own likes list',run(lookup('likes','userId','bob'),'bob'),true);
  await check('likes of a dish hidden',run(lookup('likes','postId','p'),'alice'),false);
  await check('unlike without total',commit('bob',[unlike('bob')]),false);
  await check('foreign unlike',commit('alice',[unlike('bob'),total(1)]),false);
  await check('unlike',commit('bob',[unlike('bob'),total(1)]),true);
  await check('unused collection',get('conversations/other','bob'),false);
  await check('upload',upload('main.jpg'),true);
  const reviewPhoto = (uid,name) => fetch(storage+'?name='+encodeURIComponent('made_it_images/bob/test/'+name),
    {method:'POST',headers:{...headers(uid),'Content-Type':'image/jpeg','X-Goog-Upload-Protocol':'raw'},body:Buffer.alloc(32)});
  await check('review image',reviewPhoto('bob','main.jpg'),true);
  await check('other review image',reviewPhoto('alice','main.jpg'),false);
  await check('extra review image',reviewPhoto('bob','extra.jpg'),false);
  await check('foreign upload',upload('main.jpg','bob'),false);
  await check('file type',upload('step_1.jpg','alice',20,'text/plain'),false);
  await check('oversize',upload('step_1.jpg','alice',1048577),false);
  await check('slot limit',upload('step_41.jpg'),false);
  const list=uid=>fetch(storage+'?prefix=post_images%2Falice%2Fp%2F&delimiter=%2F',{headers:headers(uid)});
  await check('cleanup list',list('alice'),true);
  await check('foreign list',list('bob'),false);
  const remove = uid => fetch(storage+'/post_images%2Falice%2Fp%2Fmain.jpg',{method:'DELETE',headers:headers(uid)});
  await check('foreign image delete',remove('bob'),false);
  await check('image delete',remove('alice'),true);
  await check('no comments read',get('posts/p/comments/c','alice'),false);
  await check('owner delete',get('posts/p','alice','DELETE'),true);
  await check('remove like of deleted dish',commit('dana',[unlike('dana')]),true);
  await check('delete incoming follow',get('follows/alice_bob','bob','DELETE'),true);
  await check('delete profile and handle',commit('alice',[{delete:pathOf('users/alice')},{delete:pathOf('handles/alice')}]),true);
  await check('handle can be reused',signup('charlie','alice'),true);
})().catch(e=>{console.error(e);process.exitCode=1});
