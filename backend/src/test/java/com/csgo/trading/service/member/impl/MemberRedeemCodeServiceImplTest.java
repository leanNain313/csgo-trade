package com.csgo.trading.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.csgo.trading.entity.member.MemberPlan;
import com.csgo.trading.entity.member.MemberRedeemCode;
import com.csgo.trading.mapper.member.MemberRedeemCodeMapper;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.member.MemberService;
import com.csgo.trading.vo.member.MemberRedeemResultVO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MemberRedeemCodeServiceImplTest {

    @Mock
    private MemberRedeemCodeMapper memberRedeemCodeMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private MemberService memberService;
    @Mock
    private MemberPlanService memberPlanService;

    @InjectMocks
    private MemberRedeemCodeServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), MemberRedeemCode.class);
    }

    private MemberRedeemCode unusedCode() {
        MemberRedeemCode code = new MemberRedeemCode();
        code.setId(10L);
        code.setCode("CSGO-ABCD-EFGH-JKLM");
        code.setLevel("PLUS");
        code.setDurationDays(30);
        code.setStatus(MemberRedeemCode.UNUSED);
        return code;
    }

    @Test
    void redeemMarksCodeUsedAndExtendsMembership() {
        MemberRedeemCode code = unusedCode();
        when(memberRedeemCodeMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(code);
        when(memberRedeemCodeMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
        LocalDateTime end = LocalDateTime.now().plusDays(30);
        when(memberService.apply(eq(7L), eq("PLUS"), eq(30), isNull(), eq("REDEEM"), eq(10L), isNull(), anyString()))
                .thenReturn(end);
        MemberPlan plan = new MemberPlan();
        plan.setLevel("PLUS");
        plan.setLevelName("进阶版");
        when(memberPlanService.planByLevel("PLUS")).thenReturn(plan);

        MemberRedeemResultVO result = service.redeem(7L, "csgo-abcd-efgh-jklm ");

        assertEquals("PLUS", result.getLevel());
        assertEquals("进阶版", result.getLevelName());
        assertEquals(30, result.getAddedDays());
        assertNotNull(result.getExpireTime());
        verify(memberRedeemCodeMapper).update(isNull(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void redeemRejectsUsedCode() {
        MemberRedeemCode code = unusedCode();
        code.setStatus(MemberRedeemCode.USED);
        when(memberRedeemCodeMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(code);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.redeem(7L, "CSGO-ABCD-EFGH-JKLM"));
        assertEquals("该兑换码已被使用", ex.getMessage());
        verify(memberService, never()).apply(anyLong(), anyString(), anyInt(), any(), anyString(), any(), any(), any());
    }

    @Test
    void redeemRejectsExpiredCode() {
        MemberRedeemCode code = unusedCode();
        code.setExpireTime(LocalDateTime.now().minusDays(1));
        when(memberRedeemCodeMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(code);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.redeem(7L, "CSGO-ABCD-EFGH-JKLM"));
        assertEquals("该兑换码已过期", ex.getMessage());
    }

    @Test
    void redeemRejectsConcurrentDoubleUse() {
        MemberRedeemCode code = unusedCode();
        when(memberRedeemCodeMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(code);
        when(memberRedeemCodeMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(0);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.redeem(7L, "CSGO-ABCD-EFGH-JKLM"));
        assertEquals("该兑换码已被使用", ex.getMessage());
    }

    @Test
    void disableRejectsUsedCode() {
        MemberRedeemCode code = unusedCode();
        code.setStatus(MemberRedeemCode.USED);
        when(memberRedeemCodeMapper.selectById(10L)).thenReturn(code);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.disable(10L));
        assertEquals("只有未使用的兑换码可以停用", ex.getMessage());
    }
}
