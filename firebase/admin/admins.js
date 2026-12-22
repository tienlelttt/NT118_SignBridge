"use strict";
// Cấp, gỡ quyền vào website quản trị. Dùng: npm run admin -- add|remove <email>  hoặc  npm run admin -- list
const crypto = require("node:crypto");
const admin = require("firebase-admin");
const { firebaseOptions } = require("./server");

async function main([command, email]) {
  const options = firebaseOptions(process.env);
  admin.initializeApp(options);
  const auth = admin.auth();
  console.log(`Project: ${options.projectId}`);

  if (command === "list") {
    let next;
    do {
      const batch = await auth.listUsers(1000, next);
      for (const u of batch.users) if (u.customClaims?.admin === true) console.log(u.email || u.uid);
      next = batch.pageToken;
    } while (next);
    return;
  }
  if (!["add", "remove"].includes(command) || !email) throw new Error("Dùng: npm run admin -- add|remove <email>  hoặc  npm run admin -- list");

  let user = await auth.getUserByEmail(email).catch((e) => {
    if (command === "add" && e.code === "auth/user-not-found") return null;
    throw e;
  });
  // Tài khoản mới hoặc chỉ đăng nhập bằng Google chưa có mật khẩu để vào website.
  if (command === "add" && !user?.providerData.some((p) => p.providerId === "password")) {
    const password = crypto.randomBytes(9).toString("base64url");
    user = user ? await auth.updateUser(user.uid, { password }) : await auth.createUser({ email, password });
    console.log(`Mật khẩu tạm (chỉ hiện một lần, đổi trong trang Người dùng sau khi đăng nhập): ${password}`);
  }
  await auth.setCustomUserClaims(user.uid, { ...user.customClaims, admin: command === "add" ? true : null });
  console.log(command === "add" ? `Đã cấp quyền quản trị cho ${email}` : `Đã gỡ quyền quản trị của ${email}`);
}

main(process.argv.slice(2)).catch((e) => {
  console.error(e.message);
  process.exitCode = 1;
});
