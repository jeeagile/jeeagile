<template>
  <div class="login_container">
    <div class="login_box">
      <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form">
        <h3 class="title">
          JeeAgile 敏捷快速开发平台
          <template v-if="tenantName">
            -- {{tenantName}}
          </template>
        </h3>
        <el-form-item prop="userName">
          <el-input v-model="loginForm.userName" type="text" auto-complete="off" placeholder="账号">
            <template #prefix><svg-icon icon-class="user" class="el-input__icon input-icon" /></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="loginForm.password" type="password" auto-complete="off" placeholder="密码"
                    @keyup.enter="handleLogin">
            <template #prefix><svg-icon icon-class="password" class="el-input__icon input-icon" /></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="code">
          <el-input v-model="loginForm.captchaCode" auto-complete="off" placeholder="验证码" style="width: 63%"
                    @keyup.enter="handleLogin">
            <template #prefix><svg-icon icon-class="validCode" class="el-input__icon input-icon" /></template>
          </el-input>
          <div class="login-code">
            <img :src="codeUrl" @click="getCodeImage" class="login-code-img"/>
          </div>
        </el-form-item>
        <el-checkbox v-model="loginForm.rememberMe" style="margin:0px 0px 25px 0px;">记住密码</el-checkbox>
        <el-form-item style="width:100%;">
          <el-button :loading="loading" size="default" type="primary" style="width:100%;"
                     @click.prevent="handleLogin">
            <span v-if="!loading">登 录</span>
            <span v-else>登 录 中...</span>
          </el-button>
        </el-form-item>
      </el-form>
    </div>
    <!--  底部  -->
    <div class="el-login-footer">
      <span>Copyright © 2021-2026 JeeAgile All Rights Reserved.</span>
    </div>
    <particles
      color="#dedede"
      :particle-opacity="0.7"
      :particles-number="80"
      shape-type="circle"
      :particle-size="4"
      lines-color="#dedede"
      :lines-width="1"
      :line-linked="true"
      :line-opacity="0.4"
      :lines-distance="150"
      :move-speed="3"
      :hover-effect="true"
      hover-mode="grab"
      :click-effect="true"
      click-mode="push"
    />
  </div>
</template>


<script>
  import { getCodeImage } from '@/api/system/kaptcha'
  import Cookies from 'js-cookie'
  import { getTenantInfo } from '@/api/system/tenant'
  import { setUserTenantId, setUserTenantSign } from '@/utils/cookie'
  import Particles from '@/components/Particles'
  export default {
    name: 'Login',
    components: { Particles },
    data() {
      return {
        codeUrl: '',
        title: this.$store.state.settings.title,
        loginForm: {
          tenantId: undefined,
          tenantSign: undefined,
          userName: 'admin',
          password: '123456',
          uuid: undefined,
          captchaCode: undefined,
          rememberMe: false
        },
        loginRules: {
          userName: [
            { required: true, trigger: 'blur', message: '用户名不能为空' }
          ],
          password: [
            { required: true, trigger: 'blur', message: '密码不能为空' }
          ],
          captchaCode: [{ required: true, trigger: 'change', message: '验证码不能为空' }]
        },
        loading: false,
        redirect: undefined,
        tenantName: undefined
      }
    },
    watch: {
      $route: {
        handler: function (route) {
          this.redirect = route.query && route.query.redirect
        },
        immediate: true
      }
    },
    created() {
      this.getAgileTenantInfo()
      this.getCodeImage()
      this.getCookie()
    },
    methods: {
      /** 获取租户信息 */
      getAgileTenantInfo() {
        const tenantId = this.$route.query?.tenantId
        const tenantSign = this.$route.query?.tenantSign
        if (tenantId && tenantSign) {
          getTenantInfo({ tenantId: tenantId, tenantSign: tenantSign }).then(res => {
            this.loginForm.tenantId = tenantId
            this.loginForm.tenantSign = tenantSign
            if (res.data?.tenantCode != 'jeeagile') {
              this.loginForm.userName = res.data?.tenantCode
              this.loginForm.password = res.data?.tenantCode
            }
            this.tenantName = res.data?.tenantName
            setUserTenantId(tenantId)
            setUserTenantSign(tenantSign)
          })
        }
      },
      /** 获取验证码 */
      getCodeImage() {
        getCodeImage().then(res => {
          this.codeUrl = 'data:image/gif;base64,' + res.data.image
          this.loginForm.uuid = res.data.uuid
        })
      },
      getCookie() {
        const userName = Cookies.get('userName')
        const rememberMe = Cookies.get('rememberMe')
        this.loginForm = {
          userName: userName === undefined ? this.loginForm.userName : userName,
          password: this.loginForm.password,
          rememberMe: rememberMe === undefined ? false : Boolean(rememberMe)
        }
      },
      handleLogin() {
        this.$refs.loginForm.validate(valid => {
          if (valid) {
            this.loading = true
            if (this.loginForm.rememberMe) {
              Cookies.set('userName', this.loginForm.userName, { expires: 30 })
              Cookies.set('rememberMe', this.loginForm.rememberMe, { expires: 30 })
            } else {
              Cookies.remove('userName')
              Cookies.remove('rememberMe')
            }
            this.$store.dispatch('auth/login', this.loginForm)
              .then(() => {
                this.$router.push({ path: this.redirect || '/' }).catch(() => {})
              })
              .catch(() => {
                this.loading = false
                this.getCodeImage()
              })
          }
        })
      }
    }
  }
</script>

<style rel="stylesheet/scss" lang="scss">
  .login_container {
    background-image: linear-gradient(-180deg, #3726e7 0%, #129dc7 100%);
    background-repeat: no-repeat;
    background-size: cover;
    height: 100%;
    // 创建层叠上下文，使粒子背景（z-index: -1）绘制在渐变之上、表单之下
    position: relative;
    z-index: 0;
  }

  .login_box {
    background-color: #2e527bb3;
    border-radius: 5px;
    position: absolute;
    left: 50%;
    top: 50%;
    transform: translate(-50%, -50%);
  }

  .title {
    margin: 0px auto 30px auto;
    text-align: center;
    color: #707070;
  }

  .login-form {
    align-items: center;
    border-radius: 6px;
    background: #ffffff;
    width: 400px;
    padding: 25px 25px 5px 25px;

    .el-input {
      height: 38px;

      input {
        height: 38px;
      }
    }

    .input-icon {
      height: 39px;
      width: 14px;
      margin-left: 2px;
    }
  }

  .login-tip {
    font-size: 13px;
    text-align: center;
    color: #bfbfbf;
  }

  .login-code {
    width: 33%;
    height: 38px;
    float: right;

    img {
      cursor: pointer;
      vertical-align: middle;
    }
  }

  .el-login-footer {
    height: 40px;
    line-height: 40px;
    position: fixed;
    bottom: 0;
    width: 100%;
    text-align: center;
    color: #fff;
    font-family: Arial;
    font-size: 12px;
    letter-spacing: 1px;
  }

  .login-code-img {
    height: 38px;
  }
</style>
