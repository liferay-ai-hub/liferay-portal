/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.admin.web.internal.portlet.action.test;

import com.liferay.account.constants.AccountPortletKeys;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountRole;
import com.liferay.account.service.AccountRoleLocalService;
import com.liferay.account.service.test.util.AccountEntryArgs;
import com.liferay.account.service.test.util.AccountEntryTestUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.exception.RoleAssignmentException;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroupRole;
import com.liferay.portal.kernel.portlet.PortletConfigFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.servlet.SessionMessages;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Brian I. Kim
 */
@RunWith(Arquillian.class)
public class SetUserAccountRolesMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testProcessAction() throws Exception {
		User user = UserTestUtil.addUser();

		AccountEntry accountEntry = AccountEntryTestUtil.addAccountEntry(
			AccountEntryArgs.withUsers(user));

		AccountRole accountRole1 = _addAccountRole(accountEntry);

		_accountRoleLocalService.associateUser(
			accountEntry.getAccountEntryId(), accountRole1.getAccountRoleId(),
			user.getUserId());

		Bundle bundle = FrameworkUtil.getBundle(
			SetUserAccountRolesMVCActionCommandTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		String message = RandomTestUtil.randomString();

		ServiceRegistration<?> serviceRegistration =
			bundleContext.registerService(
				ModelListener.class,
				new BaseModelListener<UserGroupRole>() {

					@Override
					public void onBeforeCreate(UserGroupRole userGroupRole)
						throws ModelListenerException {

						throw new ModelListenerException(
							new RoleAssignmentException(message));
					}

				},
				null);

		AccountRole accountRole2 = _addAccountRole(accountEntry);

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest(
				accountEntry, accountRole2, user);

		try {
			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());
		}
		finally {
			serviceRegistration.unregister();
		}

		RoleAssignmentException roleAssignmentException =
			(RoleAssignmentException)SessionErrors.get(
				mockLiferayPortletActionRequest, RoleAssignmentException.class);

		Assert.assertEquals(message, roleAssignmentException.getMessage());

		Assert.assertNotNull(
			SessionMessages.get(
				mockLiferayPortletActionRequest,
				_portal.getPortletId(mockLiferayPortletActionRequest) +
					SessionMessages.KEY_SUFFIX_HIDE_DEFAULT_ERROR_MESSAGE));
		Assert.assertTrue(
			_userGroupRoleLocalService.hasUserGroupRole(
				user.getUserId(), accountEntry.getAccountEntryGroupId(),
				accountRole1.getRoleId()));
		Assert.assertFalse(
			_userGroupRoleLocalService.hasUserGroupRole(
				user.getUserId(), accountEntry.getAccountEntryGroupId(),
				accountRole2.getRoleId()));

		_mvcActionCommand.processAction(
			_getMockLiferayPortletActionRequest(
				accountEntry, accountRole2, user),
			new MockLiferayPortletActionResponse());

		Assert.assertFalse(
			_userGroupRoleLocalService.hasUserGroupRole(
				user.getUserId(), accountEntry.getAccountEntryGroupId(),
				accountRole1.getRoleId()));
		Assert.assertTrue(
			_userGroupRoleLocalService.hasUserGroupRole(
				user.getUserId(), accountEntry.getAccountEntryGroupId(),
				accountRole2.getRoleId()));
	}

	private AccountRole _addAccountRole(AccountEntry accountEntry)
		throws Exception {

		return _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			accountEntry.getAccountEntryId(), RandomTestUtil.randomString(),
			null, null);
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			AccountEntry accountEntry, AccountRole accountRole, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG,
			PortletConfigFactoryUtil.create(
				_portletLocalService.getPortletById(
					AccountPortletKeys.ACCOUNT_ENTRIES_ADMIN),
				null));
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, AccountPortletKeys.ACCOUNT_ENTRIES_ADMIN);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLayout(
			_layoutLocalService.getLayout(
				_portal.getControlPanelPlid(TestPropsValues.getCompanyId())));
		themeDisplay.setUser(TestPropsValues.getUser());

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletActionRequest.setParameter(
			"accountEntryId", String.valueOf(accountEntry.getAccountEntryId()));
		mockLiferayPortletActionRequest.setParameter(
			"accountRoleIds", String.valueOf(accountRole.getAccountRoleId()));
		mockLiferayPortletActionRequest.setParameter(
			"accountUserId", String.valueOf(user.getUserId()));
		mockLiferayPortletActionRequest.setPortletSession(
			new MockPortletSession());

		return mockLiferayPortletActionRequest;
	}

	@Inject
	private AccountRoleLocalService _accountRoleLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(
		filter = "mvc.command.name=/account_admin/set_user_account_roles",
		type = MVCActionCommand.class
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private Portal _portal;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

}